import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Observable, Subject, of, throwError } from 'rxjs';
import type { Mock } from 'vitest';
import { Conversation } from '../../models/message.model';
import { MessageService } from '../../services/message.service';
import { Messages } from './messages';

describe('Messages', () => {
  const conversation: Conversation = {
    announcementId: 9,
    petName: 'Misi',
    species: 'CAT',
    type: 'LOST',
    otherUser: { id: 8, displayName: 'Mihai Rus' },
    lastMessage: {
      body: 'I saw her near the park',
      createdAt: '2026-12-04T15:29:00',
      fromMe: false,
    },
    unreadCount: 2,
  };

  let getConversations: Mock<() => Observable<Conversation[]>>;
  let fixture: ComponentFixture<Messages>;
  let element: HTMLElement;

  async function render(): Promise<void> {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: MessageService, useValue: { getConversations } }],
    });
    fixture = TestBed.createComponent(Messages);
    await fixture.whenStable();
    element = fixture.nativeElement as HTMLElement;
  }

  const text = (selector: string) =>
    element.querySelector(selector)?.textContent?.replace(/\s+/g, ' ').trim();

  beforeEach(() => {
    getConversations = vi.fn(() => of([conversation]));
  });

  it('should show a loading message until the conversations arrive', async () => {
    getConversations.mockReturnValue(new Subject<Conversation[]>());
    await render();

    expect(text('.status-message')).toBe('Loading conversations...');
  });

  it('should show the pet, the other person, the last message and its date', async () => {
    await render();

    expect(text('.conversation h2')).toBe('Misi');
    expect(text('.other-user')).toBe('Mihai Rus');
    expect(text('.last-message')).toBe('I saw her near the park');
    expect(text('.message-date')).toBe('04 Dec 2026, 15:29');
  });

  it('should link to the conversation', async () => {
    await render();

    expect(element.querySelector('a.conversation')?.getAttribute('href')).toBe('/messages/9/8');
  });

  it('should mark the conversation with unread messages', async () => {
    await render();

    expect(element.querySelector('a.conversation')?.classList).toContain('unread');
    expect(text('.unread-badge')).toBe('2 new messages');
  });

  it('should say "1 new message" for a single unread message', async () => {
    getConversations.mockReturnValue(of([{ ...conversation, unreadCount: 1 }]));
    await render();

    expect(text('.unread-badge')).toBe('1 new message');
  });

  it('should not mark a conversation that is read', async () => {
    getConversations.mockReturnValue(of([{ ...conversation, unreadCount: 0 }]));
    await render();

    expect(element.querySelector('a.conversation')?.classList).not.toContain('unread');
    expect(element.querySelector('.unread-badge')).toBeNull();
  });

  it('should say when the last message was sent by the user', async () => {
    getConversations.mockReturnValue(
      of([{ ...conversation, lastMessage: { ...conversation.lastMessage, fromMe: true } }]),
    );
    await render();

    expect(text('.last-message')).toBe('You: I saw her near the park');
  });

  it('should use the species when the pet has no name', async () => {
    getConversations.mockReturnValue(of([{ ...conversation, petName: null, species: 'DOG' }]));
    await render();

    expect(text('.conversation h2')).toBe('Dog');
  });

  it('should say when there are no conversations', async () => {
    getConversations.mockReturnValue(of([]));
    await render();

    expect(text('.empty-state h2')).toBe('No conversations yet.');
  });

  it('should say when the conversations cannot be loaded', async () => {
    getConversations.mockReturnValue(throwError(() => new HttpErrorResponse({ status: 500 })));
    await render();

    expect(text('.status-message.error')).toBe(
      'Could not load your conversations. Please try again.',
    );
  });
});
