import { CommonModule } from '@angular/common';
import { Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from './services/auth.service';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './app.component.html',
  styleUrl: './app.component.css'
})
export class AppComponent {
  readonly auth = inject(AuthService);

  roleLabel(): string {
    if (this.auth.isAdvisor()) {
      return 'CONSEILLER';
    }
    if (this.auth.isClient()) {
      return 'CLIENT';
    }
    return 'UTILISATEUR';
  }
}
