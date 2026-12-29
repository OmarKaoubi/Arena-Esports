import { Component, computed, inject, input } from '@angular/core';
import { DomSanitizer } from '@angular/platform-browser';

const ALLOWED = [/^https:\/\/player\.twitch\.tv\/\?/, /^https:\/\/www\.youtube\.com\/embed\/[\w-]{11}$/];

/** Only the two player URL shapes the backend builds are ever trusted as an iframe source. */
export function isAllowedEmbed(url: string): boolean {
  return ALLOWED.some((pattern) => pattern.test(url));
}

@Component({
  selector: 'app-stream-player',
  template: `
    <div class="player">
      @if (safeUrl(); as url) {
        <iframe [src]="url" [title]="title()" allow="autoplay; fullscreen; encrypted-media; picture-in-picture"
                allowfullscreen referrerpolicy="strict-origin-when-cross-origin"></iframe>
      } @else {
        <span class="thumb-fallback">This video address is not from Twitch or YouTube.</span>
      }
    </div>
    @if (wrongParent(); as parent) {
      <p class="hint" role="note">Twitch only plays on the host set in the backend. Open the app on “{{ parent }}” or change TWITCH_PARENT.</p>
    }`,
})
export class StreamPlayer {
  private readonly sanitizer = inject(DomSanitizer);
  readonly embedUrl = input.required<string>();
  readonly title = input('Live video');

  // computed on the string, so reloading the stream details does not restart the video
  private readonly url = computed(() => this.embedUrl());
  protected readonly safeUrl = computed(() =>
    isAllowedEmbed(this.url()) ? this.sanitizer.bypassSecurityTrustResourceUrl(this.url()) : null,
  );
  protected readonly wrongParent = computed(() => {
    const parent = isAllowedEmbed(this.url()) ? new URL(this.url()).searchParams.get('parent') : null;
    return parent && parent !== location.hostname ? parent : null;
  });
}
