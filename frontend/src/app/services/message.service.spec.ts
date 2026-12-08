import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { environment } from '../../environments/environment';
import { Conversation, MessageResponse } from '../models/message.model';
import { MessageService } from './message.service';

describe('MessageService', () => {
  const message: MessageResponse = {
    id: 1,
    senderId: 8,
    recipientId: 5,
    body: 'I saw her near the park',
    createdAt: '2026-12-04T15:29:00',
    readAt: null,
  };
  const messagesUrl = `${environment.apiUrl}/announcements/9/messages`;

  let service: MessageService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(MessageService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('should send a message about an announcement', () => {
    let result: MessageResponse | undefined;

    service.sendMessage(9, { body: 'Hello', recipientId: 8 }).subscribe((sent) => (result = sent));
    const request = http.expectOne(messagesUrl);
    request.flush(message);

    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({ body: 'Hello', recipientId: 8 });
    expect(result).toEqual(message);
  });

  it('should get the conversation with the owner when no user is given', () => {
    let result: MessageResponse[] | undefined;

    service.getConversation(9).subscribe((messages) => (result = messages));
    const request = http.expectOne(messagesUrl);
    request.flush([message]);

    expect(request.request.method).toBe('GET');
    expect(request.request.params.has('with')).toBe(false);
    expect(result).toEqual([message]);
  });

  it('should get the conversation with the given user', () => {
    service.getConversation(9, 8).subscribe();
    const request = http.expectOne((req) => req.url === messagesUrl);
    request.flush([]);

    expect(request.request.params.get('with')).toBe('8');
  });

  it('should say that a conversation was opened only after the backend answered', () => {
    let opened = 0;
    service.conversationOpened$.subscribe(() => opened++);

    service.getConversation(9).subscribe();
    expect(opened).toBe(0);

    http.expectOne(messagesUrl).flush([message]);
    expect(opened).toBe(1);
  });

  it('should not say that a conversation was opened when loading it fails', () => {
    let opened = 0;
    service.conversationOpened$.subscribe(() => opened++);

    service.getConversation(9).subscribe({ error: () => undefined });
    http.expectOne(messagesUrl).flush(null, { status: 500, statusText: 'Server Error' });

    expect(opened).toBe(0);
  });

  it('should get the conversations of the user', () => {
    let result: Conversation[] | undefined;

    service.getConversations().subscribe((conversations) => (result = conversations));
    const request = http.expectOne(`${environment.apiUrl}/conversations`);
    request.flush([]);

    expect(request.request.method).toBe('GET');
    expect(result).toEqual([]);
  });

  it('should get the number of unread messages', () => {
    let result: number | undefined;

    service.getUnreadCount().subscribe((response) => (result = response.count));
    http.expectOne(`${environment.apiUrl}/messages/unread-count`).flush({ count: 3 });

    expect(result).toBe(3);
  });
});
