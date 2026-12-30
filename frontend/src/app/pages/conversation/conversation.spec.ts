import { HttpErrorResponse } from '@angular/common/http';
import { signal } from '@angular/core';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { Observable, of, throwError } from 'rxjs';
import type { Mock } from 'vitest';
import { Announcement } from '../../models/announcement.model';
import { MessageRequest, MessageResponse } from '../../models/message.model';
import { User } from '../../models/user.model';
import { AnnouncementService } from '../../services/announcement.service';
import { AuthService } from '../../services/auth.service';
import { MessageService } from '../../services/message.service';
import { ConversationPage } from './conversation';

describe('ConversationPage', () => {
  const announcement = {
    id: 9,
    ownerId: 5,
    type: 'LOST',
    species: 'CAT',
    petName: 'Misi',
  } as Announcement;

  const owner: User = { id: 5, email: 'ana@safepaws.dev', displayName: 'Ana Pop' };
  const visitor: User = { id: 8, email: 'mihai@safepaws.dev', displayName: 'Mihai Rus' };

  const message = (id: number, senderId: number, body: string): MessageResponse => ({
    id,
    senderId,
    recipientId: senderId === 5 ? 8 : 5,
    body,
    createdAt: '2026-12-04T15:29:00',
    readAt: null,
  });

  const currentUser = signal<User | null>(visitor);

  let getById: Mock<(id: number) => Observable<Announcement>>;
  let getConversation: Mock<(id: number, withUserId?: number) => Observable<MessageResponse[]>>;
  let sendMessage: Mock<(id: number, request: MessageRequest) => Observable<MessageResponse>>;
  let fixture: ComponentFixture<ConversationPage>;
  let element: HTMLElement;

  async function render(
    announcementId = '9',
    withUserId = '5',
    beforeLoad: () => void = () => undefined,
  ): Promise<void> {
    TestBed.configureTestingModule({
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: { user: currentUser } },
        { provide: AnnouncementService, useValue: { getById } },
        { provide: MessageService, useValue: { getConversation, sendMessage } },
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: { paramMap: convertToParamMap({ announcementId, withUserId }) },
          },
        },
      ],
    });
    fixture = TestBed.createComponent(ConversationPage);
    element = fixture.nativeElement as HTMLElement;
    await fixture.whenStable();
    beforeLoad();
    await settle();
  }

  /** The messages are loaded by a timer, which starts right after the page opens. */
  async function settle(): Promise<void> {
    await fixture.whenStable();
    await new Promise((resolve) => setTimeout(resolve));
    await fixture.whenStable();
  }

  async function send(body: string): Promise<void> {
    const textarea = element.querySelector<HTMLTextAreaElement>('textarea')!;
    textarea.value = body;
    textarea.dispatchEvent(new Event('input'));
    await fixture.whenStable();
    element.querySelector('form')!.dispatchEvent(new Event('submit'));
    await settle();
  }

  const text = (selector: string) =>
    element.querySelector(selector)?.textContent?.replace(/\s+/g, ' ').trim();
  const bubbles = () =>
    [...element.querySelectorAll('.message-bubble p')].map((bubble) => bubble.textContent);

  beforeEach(() => {
    currentUser.set(visitor);
    getById = vi.fn((_id: number) => of(announcement));
    getConversation = vi.fn((_id: number, _withUserId?: number) =>
      of([message(1, 8, 'Hello'), message(2, 5, 'Hi')]),
    );
    sendMessage = vi.fn((_id: number, request: MessageRequest) => of(message(3, 8, request.body)));
  });

  describe('loading', () => {
    it.each([
      ['abc', '5'],
      ['9', '0'],
      ['-1', '5'],
      ['9', '1.5'],
    ])(
      'should not load anything for the conversation %s/%s',
      async (announcementId, withUserId) => {
        await render(announcementId, withUserId);

        expect(getById).not.toHaveBeenCalled();
        expect(text('.error-message')).toBe('Invalid conversation.');
      },
    );

    it('should show the messages of the conversation with the date of each', async () => {
      await render();

      expect(text('h1')).toBe('Conversation about Misi');
      expect(bubbles()).toEqual(['Hello', 'Hi']);
      expect(text('.message-bubble time')).toBe('04 Dec 2026, 15:29');
    });

    it('should mark the messages of the user as their own', async () => {
      await render();
      const rows = element.querySelectorAll('.message-row');

      expect(rows[0].classList).toContain('mine');
      expect(rows[1].classList).not.toContain('mine');
    });

    it('should use the species when the pet has no name', async () => {
      getById.mockReturnValue(of({ ...announcement, petName: null }));
      await render();

      expect(text('h1')).toBe('Conversation about Cat');
    });

    it('should ask for the conversation with the owner without naming them', async () => {
      await render();

      expect(getConversation).toHaveBeenCalledWith(9, undefined);
    });

    it('should ask the owner for the conversation with the other person', async () => {
      currentUser.set(owner);
      await render('9', '8');

      expect(getConversation).toHaveBeenCalledWith(9, 8);
    });

    it('should not let the owner open a conversation with themselves', async () => {
      currentUser.set(owner);
      await render('9', '5');

      expect(getConversation).not.toHaveBeenCalled();
      expect(text('.error-message')).toBe('Invalid conversation recipient.');
    });

    it('should say when there are no messages yet', async () => {
      getConversation.mockReturnValue(of([]));
      await render();

      expect(text('.status-message')).toBe('No messages in this conversation yet.');
    });

    it('should say when the announcement cannot be loaded', async () => {
      getById.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 404 })));
      await render();

      expect(getConversation).not.toHaveBeenCalled();
      expect(text('.error-message')).toBe('Could not load the announcement.');
    });

    it('should say when the messages cannot be loaded', async () => {
      getConversation.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })));
      await render();

      expect(text('.error-message')).toBe('Could not load messages. Please try again.');
    });
  });

  describe('sending', () => {
    it('should send exactly what the user wrote, without spaces around it', async () => {
      await render();

      await send('  Where did you see her?  ');

      expect(sendMessage).toHaveBeenCalledWith(9, { body: 'Where did you see her?' });
    });

    async function pressEnter(shiftKey = false): Promise<void> {
      const textarea = element.querySelector<HTMLTextAreaElement>('textarea')!;
      textarea.value = 'Is she still missing?';
      textarea.dispatchEvent(new Event('input'));
      await fixture.whenStable();
      textarea.dispatchEvent(
        new KeyboardEvent('keydown', { key: 'Enter', shiftKey, bubbles: true, cancelable: true }),
      );
      await settle();
    }

    it('should send with Enter', async () => {
      await render();

      await pressEnter();

      expect(sendMessage).toHaveBeenCalledWith(9, { body: 'Is she still missing?' });
    });

    it('should start a new line with Shift+Enter instead of sending', async () => {
      await render();

      await pressEnter(true);

      expect(sendMessage).not.toHaveBeenCalled();
    });

    it('should not add a full stop to the message of the user', async () => {
      await render();

      await send('Hello');

      expect(sendMessage.mock.calls[0][1].body).toBe('Hello');
    });

    it('should send a message of 1000 characters', async () => {
      await render();

      await send('a'.repeat(1000));

      expect(sendMessage.mock.calls[0][1].body).toHaveLength(1000);
    });

    it('should send the recipient when the owner replies', async () => {
      currentUser.set(owner);
      await render('9', '8');

      await send('Thank you');

      expect(sendMessage).toHaveBeenCalledWith(9, { body: 'Thank you', recipientId: 8 });
    });

    it('should not send an empty message', async () => {
      await render();

      await send('   ');

      expect(sendMessage).not.toHaveBeenCalled();
    });

    it('should empty the box and show the new message after sending', async () => {
      await render();
      getConversation.mockReturnValue(
        of([message(1, 8, 'Hello'), message(2, 5, 'Hi'), message(3, 8, 'Thanks')]),
      );

      await send('Thanks');

      expect(element.querySelector('textarea')!.value).toBe('');
      expect(bubbles()).toEqual(['Hello', 'Hi', 'Thanks']);
    });

    it('should say so when the conversation cannot be reloaded after sending', async () => {
      await render();
      getConversation.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })));

      await send('Hello');

      expect(sendMessage).toHaveBeenCalled();
      expect(text('.error-message')).toBe('Could not refresh the conversation.');
    });

    it('should keep the message and say so when sending fails', async () => {
      sendMessage.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })));
      await render();

      await send('Hello');

      expect(element.querySelector('textarea')!.value).toBe('Hello');
      expect(text('.message-form .error-message')).toBe(
        'Could not send your message. Please try again.',
      );
    });
  });

  describe('scrolling', () => {
    let list: HTMLElement;

    /** jsdom has no layout: give the list a height, so it can be scrolled. */
    function makeScrollable(): void {
      list = element.querySelector<HTMLElement>('.message-list')!;
      Object.defineProperty(list, 'scrollHeight', { configurable: true, value: 900 });
    }

    it('should show the newest message when the conversation opens', async () => {
      await render('9', '5', makeScrollable);

      expect(list.scrollTop).toBe(900);
    });

    it('should show a new message', async () => {
      await render('9', '5', makeScrollable);
      list.scrollTop = 100;
      getConversation.mockReturnValue(
        of([message(1, 8, 'Hello'), message(2, 5, 'Hi'), message(3, 8, 'Thanks')]),
      );

      await send('Thanks');

      expect(list.scrollTop).toBe(900);
    });

    it('should not move the list when the refresh brings no new message', async () => {
      await render('9', '5', makeScrollable);
      list.scrollTop = 100;

      await send('Hello');

      expect(list.scrollTop).toBe(100);
    });
  });
});
