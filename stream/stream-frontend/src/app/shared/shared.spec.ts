import { ChatLog } from './chat-log';
import { formatDuration, toGameCode } from './format';
import { isAllowedEmbed } from './stream-player';

const message = (id: number) => ({ id, senderName: 'p', content: `m${id}`, sentAt: '2026-01-01T00:00:00Z' });

describe('ChatLog', () => {
  it('merges history and live messages in id order without duplicates', () => {
    const log = new ChatLog();
    log.apply([message(3)]);
    expect(log.apply([message(1), message(2), message(3)]).map((m) => m.id)).toEqual([1, 2, 3]);
  });
  it('keeps a deleted message out, even if history returns it later', () => {
    const log = new ChatLog();
    log.apply([message(1), message(2)]);
    log.apply([{ id: 1, deleted: true }]);
    expect(log.apply([message(1)]).map((m) => m.id)).toEqual([2]);
  });
});

describe('format', () => {
  it('formats durations', () => {
    expect(formatDuration(42)).toBe('42 s');
    expect(formatDuration(600)).toBe('10 min');
    expect(formatDuration(3900)).toBe('1 h 5 min');
    expect(formatDuration(null)).toBe('—');
  });
  it('builds game codes the backend accepts', () => {
    expect(toGameCode('Counter-Strike 2')).toBe('counter-strike-2');
    expect(toGameCode('  Pokémon!  ')).toBe('pokemon');
    expect(toGameCode('!!!')).toBe('');
    expect(toGameCode('a'.repeat(80))).toHaveLength(50);
  });
});

describe('isAllowedEmbed', () => {
  it('accepts the two player URLs built by the backend', () => {
    expect(isAllowedEmbed('https://player.twitch.tv/?channel=abc&parent=localhost')).toBe(true);
    expect(isAllowedEmbed('https://www.youtube.com/embed/dQw4w9WgXcQ')).toBe(true);
  });
  it('rejects everything else', () => {
    for (const url of [
      'javascript:alert(1)',
      'https://evil.com/?https://player.twitch.tv/?',
      'https://player.twitch.tv.evil.com/?channel=a',
      'http://www.youtube.com/embed/dQw4w9WgXcQ',
      'https://www.youtube.com/embed/dQw4w9WgXcQ/../../redirect',
    ]) {
      expect(isAllowedEmbed(url)).toBe(false);
    }
  });
});
