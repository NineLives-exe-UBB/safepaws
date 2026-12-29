import { HttpErrorResponse } from '@angular/common/http';
import { backendErrorMessage, withFullStop } from './messages';

describe('withFullStop', () => {
  it('should add a full stop when there is none', () => {
    expect(withFullStop('Authentication is required')).toBe('Authentication is required.');
  });

  it.each(['Already done.', 'Really?', 'Watch out!'])('should leave %s as it is', (message) => {
    expect(withFullStop(message)).toBe(message);
  });

  it('should trim the spaces around it', () => {
    expect(withFullStop('  The card was declined  ')).toBe('The card was declined.');
  });
});

describe('backendErrorMessage', () => {
  const fallback = 'Could not update your details.';

  const httpError = (status: number, body: unknown) =>
    new HttpErrorResponse({ status, error: body });

  it('should fall back when the error did not come from the backend', () => {
    expect(backendErrorMessage(new Error('offline'), fallback)).toBe(fallback);
  });

  it.each([
    [400, 'Some fields are invalid'],
    [401, 'Invalid email or password'],
    [402, 'The card was declined'],
    [403, 'You can only change your own announcements'],
    [409, 'Email is already registered'],
  ])(
    'should show the message of a %i, which the backend writes for the user',
    (status, message) => {
      expect(backendErrorMessage(httpError(status, { message }), fallback)).toBe(
        withFullStop(message),
      );
    },
  );

  it.each([
    [404, 'No static resource users/me'],
    [405, 'Method Not Allowed'],
    [500, 'Internal Server Error'],
    [503, 'Service Unavailable'],
  ])('should hide the message of a %i, which is not written for the user', (status, message) => {
    expect(backendErrorMessage(httpError(status, { message }), fallback)).toBe(fallback);
  });

  it('should show the field errors, whatever the status', () => {
    const body = {
      message: 'Some fields are invalid',
      fieldErrors: [
        { field: 'reward', message: 'Reward must be a whole number' },
        { field: 'email', message: 'Email must be a valid email address' },
      ],
    };

    expect(backendErrorMessage(httpError(400, body), fallback)).toBe(
      'Reward must be a whole number. Email must be a valid email address.',
    );
  });

  it('should fall back when the backend says nothing', () => {
    expect(backendErrorMessage(httpError(400, null), fallback)).toBe(fallback);
    expect(backendErrorMessage(httpError(400, { message: '   ' }), fallback)).toBe(fallback);
  });

  it('should fall back when the message is not text', () => {
    expect(backendErrorMessage(httpError(400, { message: 42 }), fallback)).toBe(fallback);
  });
});
