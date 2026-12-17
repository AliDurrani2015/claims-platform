import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Auth, errorText } from './core/auth';

@Component({
  selector: 'app-login',
  imports: [FormsModule],
  template: `
    <section class="card narrow">
      <h1>Claims Platform</h1>
      <form (ngSubmit)="signIn()">
        <label>Username <input name="username" [(ngModel)]="username" autocomplete="username" required></label>
        <label>Password <input name="password" type="password" [(ngModel)]="password"
                               autocomplete="current-password" required></label>
        @if (error()) { <p class="error" role="alert">{{ error() }}</p> }
        <button>Sign in</button>
      </form>
      <p class="muted">Demo users, password <code>demo123</code>:</p>
      <div class="row">
        @for (u of demoUsers; track u) {
          <button type="button" class="secondary" (click)="username = u; password = 'demo123'">{{ u }}</button>
        }
      </div>
    </section>`,
})
export class Login {
  private readonly auth = inject(Auth);
  readonly demoUsers = ['alice', 'bob', 'officer.sg', 'officer2.sg', 'officer.my', 'manager'];
  readonly error = signal('');
  username = '';
  password = '';

  signIn() {
    this.auth.login(this.username, this.password).subscribe({ error: (e) => this.error.set(errorText(e)) });
  }
}
