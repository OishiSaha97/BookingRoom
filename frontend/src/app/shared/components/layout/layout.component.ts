import { Component, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatListModule } from '@angular/material/list';
import { MatMenuModule } from '@angular/material/menu';
import { MatSidenavModule } from '@angular/material/sidenav';
import { MatToolbarModule } from '@angular/material/toolbar';
import { MatTooltipModule } from '@angular/material/tooltip';
import { AuthService } from '../../../core/services/auth.service';

const DARK_MODE_KEY = 'campusbook_dark_mode';

@Component({
  selector: 'app-layout',
  standalone: true,
  imports: [
    RouterOutlet,
    RouterLink,
    RouterLinkActive,
    MatToolbarModule,
    MatButtonModule,
    MatIconModule,
    MatMenuModule,
    MatSidenavModule,
    MatListModule,
    MatTooltipModule
  ],
  templateUrl: './layout.component.html',
  styleUrl: './layout.component.scss'
})
export class LayoutComponent {
  readonly authService = inject(AuthService);
  readonly darkMode = signal<boolean>(this.loadDarkMode());
  readonly adminSidebarOpen = signal<boolean>(true);

  constructor() {
    this.applyDarkMode(this.darkMode());
  }

  toggleDarkMode(): void {
    const next = !this.darkMode();
    this.darkMode.set(next);
    localStorage.setItem(DARK_MODE_KEY, String(next));
    this.applyDarkMode(next);
  }

  toggleAdminSidebar(): void {
    this.adminSidebarOpen.update((v) => !v);
  }

  logout(): void {
    this.authService.logout();
  }

  private loadDarkMode(): boolean {
    return localStorage.getItem(DARK_MODE_KEY) === 'true';
  }

  private applyDarkMode(enabled: boolean): void {
    if (typeof document !== 'undefined') {
      document.body.classList.toggle('dark-theme', enabled);
    }
  }
}
