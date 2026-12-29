import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';

describe('App', () => {
  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [provideRouter([]), provideHttpClient()],
    }).compileComponents();
  });

  it('should create the app', () => {
    expect(TestBed.createComponent(App).componentInstance).toBeTruthy();
  });

  it('visiteur : offres visibles, pas les espaces réservés aux rôles', async () => {
    const fixture = TestBed.createComponent(App);
    await fixture.whenStable();
    const menu = (fixture.nativeElement as HTMLElement).querySelector('.menu')?.textContent ?? '';
    expect(menu).toContain('Offres');
    expect(menu).not.toContain('Espace coach');
    expect(menu).not.toContain('Autres services');   // config.ts : le coaching tourne seul
  });
});
