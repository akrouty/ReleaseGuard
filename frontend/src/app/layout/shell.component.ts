import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { AuthService, Role } from '../core/auth.service';
import { BrandComponent } from './brand.component';

interface NavItem { label: string; icon: string; path: string; roles?: Role[]; }
const mainLinks: NavItem[] = [
  { label: 'Vue d’ensemble', icon: 'pi-th-large', path: '/overview' },
  { label: 'Catalogue', icon: 'pi-box', path: '/catalog' },
  { label: 'Releases', icon: 'pi-code', path: '/releases' },
  { label: 'Évaluations', icon: 'pi-verified', path: '/evaluations' },
  { label: 'Simulations', icon: 'pi-sliders-h', path: '/simulations' }
];
const roleLinks: NavItem[] = [
  { label: 'Administration', icon: 'pi-cog', path: '/administration', roles: ['ADMIN'] },
  { label: 'Soumissions', icon: 'pi-send', path: '/submissions', roles: ['DEVELOPER'] },
  { label: 'Approbations', icon: 'pi-check-square', path: '/approvals', roles: ['REVIEWER'] }
];

@Component({
  selector: 'rg-shell', imports: [RouterLink, RouterLinkActive, RouterOutlet, ButtonModule, BrandComponent],
  templateUrl: './shell.component.html'
})
export class ShellComponent {
  readonly auth = inject(AuthService);
  readonly mainLinks = mainLinks;
  readonly roleLinks = computed(() => roleLinks.filter(link => this.auth.hasAnyRole(link.roles ?? [])));
  readonly menuOpen = signal(false);
  closeMenu(): void { this.menuOpen.set(false); }
}
