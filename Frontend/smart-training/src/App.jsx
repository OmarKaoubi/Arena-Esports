import { useEffect, useState } from 'react';
import { api, keycloak, sites } from './api';

const gameName = id => `Jeu ${id}`;

export default function App() {
  const me = keycloak.authenticated ? keycloak.tokenParsed : null;
  const [query, setQuery] = useState('');
  const [found, setFound] = useState([]);
  const [playerId, setPlayerId] = useState(new URLSearchParams(location.search).get('player') ?? me?.sub ?? '');
  const [stats, setStats] = useState(null);
  const [streams, setStreams] = useState([]);
  const [offers, setOffers] = useState([]);
  const [fits, setFits] = useState([]);
  const [plans, setPlans] = useState([]);
  const [error, setError] = useState('');
  const staff = me?.realm_access?.roles?.some(r => r === 'ADMIN' || r === 'ORGANIZER');
  const canPlan = me && (me.sub === playerId || staff);

  useEffect(() => {
    if (query.trim().length < 2) { setFound([]); return; }
    let stale = false;
    const t = setTimeout(() => api(`/players?q=${encodeURIComponent(query)}`)
      .then(r => !stale && setFound(r)).catch(e => setError(e.message)), 250);
    return () => { stale = true; clearTimeout(t); };
  }, [query]);

  useEffect(() => {
    if (!playerId) return;
    let stale = false;
    setStats(null); setStreams([]); setOffers([]); setFits([]);
    api(`/players/${playerId}/streams`).then(s => !stale && setStreams(s)).catch(() => {});
    api(`/players/${playerId}/coaching`).then(o => !stale && setOffers(o)).catch(() => {});
    setPlans([]); setError('');
    Promise.all([api(`/players/${playerId}/stats`), api(`/players/${playerId}/matches-fit`),
      canPlan ? api(`/players/${playerId}/training-plans`) : []])
      .then(([s, f, p]) => { if (!stale) { setStats(s); setFits(f); setPlans(p); } })
      .catch(e => !stale && setError(e.message));
    return () => { stale = true; };
  }, [playerId]);

  const generate = gameId => api(`/players/${playerId}/training-plans?game_id=${gameId}`, { method: 'POST' })
    .then(p => setPlans(list => [p, ...list])).catch(e => setError(e.message));

  return (
    <div className="wrap">
      <header>
        <h1>Smart Training &amp; Matching</h1>
        <nav><a href={sites.tournaments}>Tournois</a> <a href={sites.stream}>Arena Live</a> <a href={sites.coaching}>Coaching</a> <a href={sites.store}>Boutique</a> <a href={sites.recruitment}>Recrutement</a></nav>
        {me
          ? <span>{me.name ?? me.preferred_username} <button onClick={() => keycloak.logout()}>Déconnexion</button></span>
          : <button onClick={() => keycloak.login()}>Se connecter</button>}
      </header>

      <section>
        <input placeholder="Chercher un joueur (ex. Wassim)" value={query} onChange={e => setQuery(e.target.value)} />
        {found.map(p => (
          <button key={p.id} className="chip" onClick={() => { setPlayerId(p.id); setQuery(''); }}>{p.displayName}</button>
        ))}
      </section>

      {error && <p className="error">{error}</p>}
      {!playerId && <p className="muted">Connectez-vous ou cherchez un joueur.</p>}

      {stats && <>
        <h2>{stats.displayName}</h2>
        <section>
          <p className="muted"><a href={`${sites.tournaments}/players/${stats.playerId}`}>@{stats.username}</a> · membre depuis le {new Date(stats.memberSince).toLocaleDateString('fr-FR')}</p>
          {stats.bio && <p>{stats.bio}</p>}
          <div className="kpis">
            {[['Matchs', stats.totals.matches], ['Victoires', stats.totals.wins], ['Défaites', stats.totals.losses],
              ['Réussite', `${stats.totals.winRate} %`], ['Jeux', stats.games.length], ['Tournois', stats.tournamentsJoined]]
              .map(([label, value]) => <div key={label}><b>{value}</b><span>{label}</span></div>)}
          </div>
        </section>
        {streams.length > 0 && <section>
          <h3>Directs</h3>
          <ul className="streams">
            {streams.map(s => (
              <li key={s.id}>
                {s.live && <b className="live">EN DIRECT</b>} <a href={`${sites.stream}/streams/${s.id}${s.live ? '' : '/replays'}`}>{s.title}</a>
                <span className="muted"> · {s.gameName}{!s.live && ` · ${new Date(s.startedAt).toLocaleDateString('fr-FR')} · revoir la partie`}</span>
              </li>
            ))}
          </ul>
        </section>}
        {stats.games.length === 0 && <p className="muted">Aucun match classé : jouez d'abord un match.</p>}
        <div className="grid">
          {stats.games.map(g => (
            <section key={g.gameId}>
              <h3>{gameName(g.gameId)} · ELO {g.elo}</h3>
              <p>{g.wins} V / {g.losses} D ({g.winRate} %)</p>
              <p>Forme : {g.recentForm.join(' ') || '—'}</p>
              <p>Classement : {g.rank ? `${g.rank}${g.rank === 1 ? 'er' : 'e'} sur ${g.rankedPlayers}` : '—'}</p>
              <p>Manches : {g.roundsWon} gagnées, {g.roundsLost} perdues</p>
              <p>Série en cours : {g.currentStreak} · meilleure : {g.bestStreak} V</p>
              {offers.some(o => o.gameId === g.gameId) && <>
                <h4>Progresser avec un coach</h4>
                <ul className="streams">
                  {offers.filter(o => o.gameId === g.gameId).map(o => (
                    <li key={o.id}><a href={`${sites.coaching}/?coach=${o.coachId}`}>{o.title}</a>
                      <span className="muted"> · {o.coach} · {o.durationMinutes} min · {o.price} €</span></li>
                  ))}
                </ul>
              </>}
              {canPlan && <button onClick={() => generate(g.gameId)}>Générer un plan d'entraînement</button>}
            </section>
          ))}
        </div>

        {plans.length > 0 && <Plan plan={plans[0]} />}

        {stats.history.length > 0 && <section>
          <h2>Derniers matchs</h2>
          <div className="scroll">
            <table>
              <thead><tr><th>Résultat</th><th>Adversaire</th><th>Score</th><th>Jeu</th><th>Compétition</th></tr></thead>
              <tbody>
                {stats.history.map(m => (
                  <tr key={m.matchId}>
                    <td className={m.won ? 'win' : 'loss'}>{m.won ? 'Victoire' : 'Défaite'}</td>
                    <td><button className="link" onClick={() => setPlayerId(m.opponentId)}>{m.opponent}</button></td>
                    <td>{m.score} – {m.opponentScore}</td>
                    <td>{gameName(m.gameId)}</td>
                    <td>{m.tournament}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>}

        {fits.length > 0 && <>
          <h2>Compatibilité avec les organisations</h2>
          <div className="grid">
            {fits.map(f => (
              <section key={f.organisation.id}>
                <h3>{f.organisation.name} <b className="score">{f.score}/100</b></h3>
                <p className="muted">{f.organisation.city} · {gameName(f.organisation.gameId)} · {f.verdict}</p>
                <p>{f.organisation.description}</p>
                {f.breakdown.map(b => (
                  <div key={b.label} className="bar">
                    <span>{b.label} {b.points}/{b.max}</span>
                    <progress value={b.points} max={b.max} />
                  </div>
                ))}
              </section>
            ))}
          </div>
        </>}
      </>}
    </div>
  );
}

function Plan({ plan }) {
  return (
    <section>
      <h2>Plan d'entraînement · {gameName(plan.gameId)}</h2>
      {plan.outdated && <p className="error">Un match a été joué depuis : générez un nouveau plan.</p>}
      <p>Niveau {plan.level} · objectif ELO {plan.targetElo}</p>
      <ul>{plan.focus.map(f => <li key={f.title}><b>{f.title}</b> : {f.reason}</li>)}</ul>
      <div className="grid">
        {plan.weeks.map(w => (
          <article key={w.week}>
            <h3>Semaine {w.week} · {w.theme}</h3>
            <p className="muted">{w.hours} h</p>
            <ul>{w.sessions.map(s => <li key={s}>{s}</li>)}</ul>
          </article>
        ))}
      </div>
    </section>
  );
}
