import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService, safeReturnUrl } from '../../services/auth.service';
import { showFieldErrors } from '../../shared/messages';
import {
  checkPasswordRules,
  displayNameValidator,
  emailValidator,
  PASSWORD_PATTERN,
  PasswordRule,
  passwordsMatchValidator,
} from '../../shared/account-rules';

@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './register.html',
  styleUrl: '../../shared/auth-page.css',
})
export class Register {
  private readonly fb = inject(FormBuilder);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  protected readonly submitting = signal(false);
  protected readonly errorMessage = signal('');

  protected readonly form = this.fb.nonNullable.group(
    {
      email: ['', [Validators.required, emailValidator]],
      displayName: ['', [Validators.required, displayNameValidator]],
      password: ['', [Validators.required, Validators.pattern(PASSWORD_PATTERN)]],
      confirmPassword: ['', Validators.required],
    },
    { validators: passwordsMatchValidator('password', 'confirmPassword') },
  );

  protected get passwordsMismatch(): boolean {
    return this.form.hasError('passwordsMismatch') && this.form.controls.confirmPassword.touched;
  }

  protected get passwordRules(): PasswordRule[] {
    return checkPasswordRules(this.form.controls.password.value);
  }

  protected onSubmit(): void {
    this.form.markAllAsTouched();
    this.errorMessage.set('');

    if (this.form.invalid || this.submitting()) {
      return;
    }

    this.submitting.set(true);

    const values = this.form.getRawValue();

    this.authService
      .register({
        email: values.email.trim(),
        displayName: values.displayName.trim(),
        password: values.password,
      })
      .subscribe({
        next: () => {
          this.submitting.set(false);

          const returnUrl = this.route.snapshot.queryParamMap.get('returnUrl');
          this.router.navigateByUrl(safeReturnUrl(returnUrl));
        },
        error: (error: unknown) => {
          this.submitting.set(false);
          this.showBackendErrors(error);
        },
      });
  }

  private showBackendErrors(error: unknown): void {
    if (showFieldErrors(this.form, error)) {
      return;
    }

    if (error instanceof HttpErrorResponse && error.status === 409) {
      this.form.controls.email.setErrors({
        ...this.form.controls.email.errors,
        server: 'This email address is already registered.',
      });
      this.form.controls.email.markAsTouched();
      return;
    }

    this.errorMessage.set('Could not create your account. Please try again.');
  }

  protected serverError(field: string): string | null {
    return this.form.get(field)?.getError('server') ?? null;
  }
}
