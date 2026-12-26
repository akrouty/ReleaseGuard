import { Component, computed, ElementRef, HostListener, inject, OnDestroy, signal, ViewChild } from '@angular/core';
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
export class ShellComponent implements OnDestroy {
  readonly auth = inject(AuthService);
  readonly mainLinks = mainLinks;
  readonly roleLinks = computed(() => roleLinks.filter(link => this.auth.hasAnyRole(link.roles ?? [])));
  readonly menuOpen = signal(false);
  private readonly media = window.matchMedia('(max-width: 680px)');
  readonly isMobile = signal(this.media.matches);
  @ViewChild('menuButton') private menuButton?: ElementRef<HTMLButtonElement>;
  @ViewChild('sidebar') private sidebar?: ElementRef<HTMLElement>;
  private readonly resize = () => { this.isMobile.set(this.media.matches); if (!this.media.matches) this.menuOpen.set(false); };
  constructor() { this.media.addEventListener('change', this.resize); }
  openMenu(): void {
    this.menuOpen.set(true);
    requestAnimationFrame(() => this.sidebar?.nativeElement.querySelector<HTMLElement>('button, a')?.focus());
  }
  closeMenu(): void {
    const wasOpen = this.menuOpen();
    this.menuOpen.set(false);
    if (wasOpen && this.isMobile()) requestAnimationFrame(() => this.menuButton?.nativeElement.focus());
  }
  @HostListener('document:keydown.escape') onEscape(): void {
    if (this.menuOpen()) this.closeMenu();
  }
  @HostListener('document:keydown.tab', ['$event']) onTab(event: Event): void {
    if (!this.isMobile() || !this.menuOpen() || !this.sidebar) return;
    const keyboard = event as KeyboardEvent;
    const elements = Array.from(this.sidebar.nativeElement.querySelectorAll<HTMLElement>('button, a[href]'));
    const first = elements[0], last = elements[elements.length - 1];
    if (keyboard.shiftKey && document.activeElement === first) { event.preventDefault(); last?.focus(); }
    else if (!keyboard.shiftKey && document.activeElement === last) { event.preventDefault(); first?.focus(); }
  }
  ngOnDestroy(): void { this.media.removeEventListener('change', this.resize); }
}
