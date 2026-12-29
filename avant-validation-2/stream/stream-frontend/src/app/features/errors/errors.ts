import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { EmptyState } from '../../shared/ui';

@Component({
  imports: [EmptyState, RouterLink],
  template: `<app-empty heading="You don't have access to this page" text="Your account lacks the role it needs.">
    <a class="btn btn-primary" routerLink="/streams">Back to streams</a></app-empty>`,
})
export class Forbidden {}

@Component({
  imports: [EmptyState, RouterLink],
  template: `<app-empty heading="Page not found" text="The address may be wrong or the page was removed.">
    <a class="btn btn-primary" routerLink="/streams">Back to streams</a></app-empty>`,
})
export class NotFound {}
