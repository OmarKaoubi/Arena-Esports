import { useEffect, useState } from 'react';
import { api, keycloak, loadGames, sites } from './api';

/** Rempli une fois au démarrage ; App se redessine à l'arrivée du catalogue. */
let games = [];
const game = id => games.find(g => g.id === id);
const gameName = id => game(id)?.name ?? `Jeu ${id}`;
const art = (id, kind) => { const g = game(id); return g && sites.tournaments + (g[kind] ?? `/games/${g.slug}.svg`); };
const Art = ({ id, kind, className }) => {
  const src = art(id, kind);
  return src ? <img key={src} src={src} className={className} alt="" loading="lazy" onError={e => { e.currentTarget.style.display = 'none'; }} /> : null;
};

export default function App() {
  const me = keycloak.authenticated ? keycloak.tokenParsed : null;
  const [, setReady] = useState(false);
  useEffect(() => { loadGames().then(g => { games = g; setReady(true); }); }, []);
  const [searching, setSearching] = useState(false);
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
  const mine = !!me && me.sub === playerId;       // sans ?player=, le site ouvre l'entraînement du compte connecté
  const canPlan = mine || staff;
  const show = id => { setPlayerId(id); setSearching(false); setQuery(''); scrollTo(0, 0); };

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
    <div className="layout">
      <aside>
        <a className="brand" href="/">
          <svg viewBox="0 0 64 64" width="40" height="40" aria-hidden="true"><defs><linearGradient id="lg" x1="0" y1="0" x2="1" y2="1"><stop offset="0" stopColor="#7c5cff" /><stop offset="1" stopColor="#22d3ee" /></linearGradient></defs><rect width="64" height="64" rx="16" fill="url(#lg)" /><path d="M32 12 50 50h-8l-3-8H25l-3 8h-8z M28 34h8l-4-11z" fill="#080a14" /></svg>
          <span>NEXUSPLAY<small>SMART TRAINING</small></span>
        </a>
        <nav aria-label="Autres services">
          <a className={mine ? 'on' : ''} href="/">Mon entraînement</a>
          <a href={sites.tournaments}>Tournois et matchs</a><a href={sites.stream}>Arena Live</a><a href={sites.coaching}>Coaching</a><a href={sites.store}>Boutique</a><a href={sites.recruitment}>Recrutement</a>
        </nav>
        <div className="me">{me
          ? <><b>{me.name ?? me.preferred_username}</b><button className="ghost" onClick={() => keycloak.logout()}>Déconnexion</button></>
          : <button onClick={() => keycloak.login()}>Se connecter</button>}</div>
      </aside>
      <main>
      <header className="banner">
        <Art id={stats?.games[0]?.gameId ?? 2} kind="backgroundUrl" />
        <div>
          <h1>{mine ? 'Mon entraînement' : stats ? stats.displayName : 'Analyse ton jeu, progresse plus vite'}</h1>
          <p>{mine ? `${stats?.displayName ?? me.name ?? me.preferred_username} · tes statistiques, ton plan et les équipes qui te correspondent.`
            : stats ? 'Statistiques calculées sur ses matchs NexusPlay et équipes compatibles.'
            : 'Statistiques, plan d’entraînement personnalisé et équipes compatibles, à partir de tes vrais matchs.'}</p>
        </div>
      </header>

      {!me && !playerId && <section>
        <h2>Connecte-toi pour voir ton entraînement</h2>
        <p className="muted">Ton compte NexusPlay suffit : tes statistiques et ton plan s'affichent tout de suite.</p>
        <button onClick={() => keycloak.login()}>Se connecter</button>
      </section>}

      <div className="tools">
        {me && !mine && <button onClick={() => { history.replaceState(null, '', '/'); show(me.sub); }}>← Mon entraînement</button>}
        <button className="ghost" aria-expanded={searching} onClick={() => { setSearching(!searching); setQuery(''); }}>{searching ? 'Fermer la recherche' : 'Voir un autre joueur'}</button>
      </div>
      {searching && <section>
        <input autoFocus aria-label="Chercher un joueur" placeholder="Chercher un joueur (ex. Wassim)" value={query} onChange={e => setQuery(e.target.value)} />
        {found.map(p => <button key={p.id} className="chip" onClick={() => show(p.id)}>{p.displayName}</button>)}
      </section>}

      {error && <p className="error">{error}</p>}

      {stats && <>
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
        {stats.games.length === 0 && (canPlan
          ? <Starter key={playerId} playerId={playerId} saved={plans.find(p => p.starter)} />
          : <p className="muted">Ce joueur n'a pas encore joué de match classé.</p>)}
        <div className="grid">
          {stats.games.map(g => (
            <section key={g.gameId} className="gamecard" style={{ '--accent': game(g.gameId)?.accent }}>
              <Art id={g.gameId} kind="bannerUrl" className="shot" />
              <h3>{gameName(g.gameId)} <b className="score">{g.elo} ELO</b></h3>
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

        {stats.games.length > 0 && plans.length > 0 && <Plan plan={plans[0]} />}

        {stats.history.length > 0 && <section>
          <h2>Derniers matchs</h2>
          <div className="scroll">
            <table>
              <thead><tr><th>Résultat</th><th>Adversaire</th><th>Score</th><th>Jeu</th><th>Compétition</th></tr></thead>
              <tbody>
                {stats.history.map(m => (
                  <tr key={m.matchId}>
                    <td className={m.won ? 'win' : 'loss'}>{m.won ? 'Victoire' : 'Défaite'}</td>
                    <td><button className="link" onClick={() => show(m.opponentId)}>{m.opponent}</button></td>
                    <td>{m.score} – {m.opponentScore}</td>
                    <td><span className="gm"><Art id={m.gameId} kind="coverUrl" />{gameName(m.gameId)}</span></td>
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
      <footer className="legal">Projet universitaire à but non lucratif. Les noms et visuels des jeux appartiennent à leurs éditeurs, qui n'approuvent ni ne parrainent ce projet.
        NexusPlay was created under Riot Games' "Legal Jibber Jabber" policy using assets owned by Riot Games. Riot Games does not endorse or sponsor this project.</footer>
      </main>
    </div>
  );
}

const LEVELS = [['DEBUTANT', 'Je débute'], ['REGULIER', 'Je joue régulièrement'], ['COMPETITEUR', "J'ai déjà fait de la compétition"]];

/** Joueur sans match : un plan tout de suite, d'après son prochain tournoi, puis ajusté à son niveau et à son temps. */
function Starter({ playerId, saved }) {
  const [choice, setChoice] = useState({ game: saved?.gameId, level: saved?.declaredLevel ?? 'DEBUTANT', hours: saved?.weeklyHours ?? 5 });
  const [plan, setPlan] = useState(null);
  const [offers, setOffers] = useState([]);
  const [kept, setKept] = useState(!!saved);
  const [error, setError] = useState('');
  const change = part => { setChoice(c => ({ ...c, game: plan?.gameId, ...part })); setKept(false); };
  const query = game => `level=${choice.level}&hours=${choice.hours}${game ? `&game_id=${game}` : ''}`;

  useEffect(() => {
    let stale = false;
    setError('');
    api(`/players/${playerId}/starter-plan?${query(choice.game)}`).then(p => !stale && setPlan(p)).catch(e => !stale && setError(e.message));
    return () => { stale = true; };
  }, [playerId, choice]);
  useEffect(() => {
    if (!plan?.gameId) return;
    let stale = false;
    setOffers([]);
    api(`/players/${playerId}/coaching?game_id=${plan.gameId}`).then(o => !stale && setOffers(o)).catch(() => {});
    return () => { stale = true; };
  }, [playerId, plan?.gameId]);

  const keep = () => api(`/players/${playerId}/training-plans?${query(plan.gameId)}`, { method: 'POST' })
    .then(() => setKept(true)).catch(e => setError(e.message));

  if (!plan) return error ? <p className="error">{error}</p> : <p className="muted">Préparation de ton plan…</p>;
  const t = plan.tournament;
  return <>
    <section>
      <h2>Ton plan de départ</h2>
      <div className="choices">
        <label>Jeu<select value={plan.gameId} onChange={e => change({ game: Number(e.target.value) })}>
          {(games.some(g => g.id === plan.gameId) ? games : [{ id: plan.gameId, name: gameName(plan.gameId) }]).map(g => <option key={g.id} value={g.id}>{g.name}</option>)}
        </select></label>
        <label>Niveau<select value={choice.level} onChange={e => change({ level: e.target.value })}>
          {LEVELS.map(([v, label]) => <option key={v} value={v}>{label}</option>)}
        </select></label>
        <label>Temps par semaine<select value={choice.hours} onChange={e => change({ hours: Number(e.target.value) })}>
          {[3, 5, 8, 12].map(h => <option key={h} value={h}>{h} heures</option>)}
        </select></label>
        <button disabled={kept} onClick={keep}>{kept ? 'Plan enregistré ✓' : 'Enregistrer ce plan'}</button>
      </div>
      {error && <p className="error">{error}</p>}
      <h3>Pourquoi ce plan</h3>
      <ul>{plan.basis.map(b => <li key={b}>{b}</li>)}</ul>
      <p>{t
        ? <a href={`${sites.tournaments}/tournaments/${t.id}`}>{t.registered ? `Voir « ${t.name} »` : `S'inscrire à « ${t.name} »`}</a>
        : <a href={`${sites.tournaments}/tournaments`}>Voir les tournois</a>}
        <span className="muted"> · après ton premier match, le plan sera calculé sur tes vrais résultats.</span></p>
      {offers.length > 0 && <>
        <h3>Progresser avec un coach</h3>
        <ul className="streams">{offers.map(o => (
          <li key={o.id}><a href={`${sites.coaching}/?coach=${o.coachId}`}>{o.title}</a>
            <span className="muted"> · {o.coach} · {o.durationMinutes} min · {o.price} €</span></li>
        ))}</ul>
      </>}
    </section>
    <Plan plan={plan} />
  </>;
}

function Plan({ plan }) {
  return (
    <section>
      <h2>Plan d'entraînement · {gameName(plan.gameId)}</h2>
      {plan.outdated && <p className="error">Un match a été joué depuis : générez un nouveau plan.</p>}
      <p>Niveau {plan.level} · objectif ELO {plan.targetElo}</p>
      <ul>{plan.focus.map(f => <li key={f.title}><b>{f.title}</b> : {f.reason}</li>)}</ul>
      <div className="grid weeks">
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
