import { FormControl, FormGroup } from '@angular/forms';

import {
  checkPasswordRules,
  displayNameValidator,
  PASSWORD_PATTERN,
  passwordsMatchValidator,
} from './account-rules';

describe('account rules', () => {
  describe('PASSWORD_PATTERN', () => {
    it('should accept a password that meets every rule', () => {
      expect(PASSWORD_PATTERN.test('SafePaws1!')).toBe(true);
      expect(PASSWORD_PATTERN.test('Ăbcdefg1!')).toBe(true);
    });

    it('should not count a letter with diacritics as a special character, like the backend', () => {
      expect(PASSWORD_PATTERN.test('Abcdefg1ă')).toBe(false);
    });

    it('should reject a password that breaks any rule', () => {
      expect(PASSWORD_PATTERN.test('Safe1!')).toBe(false);
      expect(PASSWORD_PATTERN.test('safepaws1!')).toBe(false);
      expect(PASSWORD_PATTERN.test('SafePaws!!')).toBe(false);
      expect(PASSWORD_PATTERN.test('SafePaws12')).toBe(false);
    });
  });

  it('should tick each password rule that is met', () => {
    expect(checkPasswordRules('Ăbcdefgh').map((rule) => rule.valid)).toEqual([
      true,
      true,
      false,
      false,
    ]);
  });

  describe('passwordsMatchValidator', () => {
    const form = (password: string, confirmation: string) =>
      new FormGroup(
        { password: new FormControl(password), confirmation: new FormControl(confirmation) },
        { validators: passwordsMatchValidator('password', 'confirmation') },
      );

    it('should say nothing until both are typed', () => {
      expect(form('SafePaws1!', '').errors).toBeNull();
    });

    it('should compare the password with its confirmation', () => {
      expect(form('SafePaws1!', 'SafePaws1!').errors).toBeNull();
      expect(form('SafePaws1!', 'SafePaws2!').errors).toEqual({ passwordsMismatch: true });
    });
  });

  describe('displayNameValidator', () => {
    const check = (value: string) =>
      displayNameValidator(new FormControl(value, { nonNullable: true }));

    it('should leave an empty name to Validators.required', () => {
      expect(check('')).toBeNull();
    });

    it('should treat a name of only spaces as empty', () => {
      expect(check('   ')).toEqual({ required: true });
    });

    it('should count the characters without the spaces around them', () => {
      expect(check(' A ')).toEqual({ displayNameLength: true });
      expect(check(' Al ')).toBeNull();
      expect(check('a'.repeat(50))).toBeNull();
      expect(check('a'.repeat(51))).toEqual({ displayNameLength: true });
    });
  });
});
