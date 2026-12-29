-- Jeux réels. Textes écrits pour NexusPlay ; noms de personnages, skins et équipes officiels (voir Documentation/ASSETS.md).
INSERT INTO games (id, slug, name, publisher, developer, release_year, categories, team_format, tagline, description, logo_url, cover_url, banner_url, background_url, accent, official_url) VALUES
(1, 'league-of-legends', 'League of Legends', 'Riot Games', 'Riot Games', 2009, 'MOBA,Stratégie,Compétitif', '5 contre 5', 'Détruis le Nexus adverse avant qu''il ne détruise le tien.', 'Deux équipes de cinq champions s''affrontent sur la Faille de l''invocateur. Chacun gagne de l''or et de l''expérience, défend ses tourelles et choisit le bon moment pour le combat d''équipe. La phase de draft compte autant que les réflexes : une composition équilibrée part avec un avantage.', NULL, '/games/official/league-of-legends/cover.webp', '/games/official/league-of-legends/banner.webp', '/games/official/league-of-legends/background.webp', '#c89b3c', 'https://www.leagueoflegends.com/fr-fr/'),
(2, 'valorant', 'VALORANT', 'Riot Games', 'Riot Games', 2020, 'FPS tactique,Compétitif', '5 contre 5', 'La précision d''un tireur, les pouvoirs d''un agent.', 'Une équipe attaque et pose le Spike, l''autre défend. Une seule vie par manche, une économie à gérer entre les manches, et des agents dont les compétences ouvrent ou bloquent les accès. La première équipe à treize manches gagne.', NULL, '/games/official/valorant/cover.webp', '/games/official/valorant/banner.webp', '/games/official/valorant/background.webp', '#ff4655', 'https://playvalorant.com/fr-fr/'),
(3, 'counter-strike-2', 'Counter-Strike 2', 'Valve', 'Valve', 2023, 'FPS tactique,Compétitif', '5 contre 5', 'Le tir tactique qui a créé l''esport moderne.', 'Terroristes et antiterroristes se disputent deux sites de bombe. Pas de pouvoirs : placement, contrôle du recul, grenades et argent bien dépensé font la différence. Successeur de CS:GO, avec des fumigènes qui réagissent aux tirs et aux explosions.', '/games/official/counter-strike-2/logo.svg', '/games/official/counter-strike-2/cover.webp', '/games/official/counter-strike-2/banner.webp', '/games/official/counter-strike-2/background.webp', '#f0a830', 'https://www.counter-strike.net/'),
(4, 'rocket-league', 'Rocket League', 'Psyonix', 'Psyonix', 2015, 'Sport,Véhicules,Compétitif', '3 contre 3', 'Du football. Avec des voitures-fusées.', 'Deux équipes, un ballon géant, cinq minutes. Le boost permet de décoller et de frapper le ballon en l''air. Facile à comprendre, très long à maîtriser : tout se joue sur le placement et la rotation des coéquipiers.', '/games/official/rocket-league/logo.webp', '/games/official/rocket-league/cover.webp', '/games/official/rocket-league/banner.webp', '/games/official/rocket-league/background.webp', '#1f8fff', 'https://www.rocketleague.com/'),
(5, 'fortnite', 'Fortnite', 'Epic Games', 'Epic Games', 2017, 'Battle royale,Construction,Compétitif', 'Solo, duo ou section', 'Cent joueurs, une île, une victoire royale.', 'Saute du bus, équipe-toi, reste dans la zone. La construction transforme chaque duel : murs, rampes et modifications se posent en une fraction de seconde. Le mode Zéro construction garde le tir et le placement.', '/games/official/fortnite/logo.svg', '/games/official/fortnite/cover.webp', '/games/official/fortnite/banner.webp', '/games/official/fortnite/background.webp', '#9d4dff', 'https://www.fortnite.com/'),
(6, 'call-of-duty', 'Call of Duty', 'Activision', 'Infinity Ward, Treyarch', 2003, 'FPS,Action,Compétitif', '4 contre 4', 'Le FPS nerveux, de la campagne au multijoueur.', 'Parties courtes, réapparition immédiate et objectifs à tenir : la série vise le rythme. En compétition, deux équipes de quatre alternent Point stratégique, Recherche et destruction et un troisième mode. Warzone, son battle royale, est gratuit.', '/games/official/call-of-duty/logo.webp', '/games/official/call-of-duty/cover.webp', '/games/official/call-of-duty/banner.webp', '/games/official/call-of-duty/background.webp', '#7bc043', 'https://www.callofduty.com/fr'),
(7, 'grand-theft-auto-v', 'Grand Theft Auto V', 'Rockstar Games', 'Rockstar North', 2013, 'Action,Monde ouvert,Courses', 'Solo, ou 30 joueurs en ligne', 'Los Santos, trois braqueurs, un monde ouvert.', 'Michael, Franklin et Trevor préparent les plus gros coups de Los Santos. En ligne, GTA Online réunit jusqu''à trente joueurs : courses, braquages et duels créés par la communauté. Sur NexusPlay, les tournois se jouent sur les courses de GTA Online.', '/games/official/grand-theft-auto-v/logo.webp', '/games/official/grand-theft-auto-v/cover.webp', '/games/official/grand-theft-auto-v/banner.webp', '/games/official/grand-theft-auto-v/background.webp', '#57b560', 'https://www.rockstargames.com/fr/gta-v'),
(8, 'ea-sports-fc-26', 'EA SPORTS FC 26', 'Electronic Arts', 'EA Canada, EA Romania', 2025, 'Sport,Football,Compétitif', '1 contre 1 ou 11 contre 11', 'Le football, de Clubs à Ultimate Team.', 'Le simulateur de football d''EA Sports. Ultimate Team pour composer son équipe de rêve, Clubs pour jouer avec ses amis, Carrière pour diriger un effectif. En duel, la patience en défense gagne plus de matchs que les gestes techniques.', NULL, '/games/official/ea-sports-fc-26/cover.webp', '/games/official/ea-sports-fc-26/banner.webp', '/games/official/ea-sports-fc-26/background.webp', '#22e07a', 'https://www.ea.com/fr/games/ea-sports-fc'),
(9, 'dota-2', 'Dota 2', 'Valve', 'Valve', 2013, 'MOBA,Stratégie,Compétitif', '5 contre 5', 'Plus de cent héros, aucune partie identique.', 'Cinq héros par équipe, trois voies et un Ancien à détruire. Tous les héros sont gratuits, l''économie est plus punitive que dans les autres MOBA et une erreur se paie cher. The International est son championnat du monde.', '/games/official/dota-2/logo.webp', '/games/official/dota-2/cover.webp', '/games/official/dota-2/banner.webp', '/games/official/dota-2/background.webp', '#c23c2a', 'https://www.dota2.com/'),
(10, 'rainbow-six-siege', 'Rainbow Six Siege', 'Ubisoft', 'Ubisoft Montréal', 2015, 'FPS tactique,Destruction,Compétitif', '5 contre 5', 'Un mur n''est qu''une porte de plus.', 'Attaquants et défenseurs s''affrontent dans des bâtiments destructibles. Drones, renforts, pièges et information : la phase de préparation décide souvent de la suite. Chaque agent apporte un gadget unique.', '/games/official/rainbow-six-siege/logo.webp', '/games/official/rainbow-six-siege/cover.webp', '/games/official/rainbow-six-siege/banner.webp', '/games/official/rainbow-six-siege/background.webp', '#e8b923', 'https://www.ubisoft.com/fr-fr/game/rainbow-six/siege');

INSERT INTO game_items (game_id, kind, name, subtitle, description, image_url) VALUES
(1, 'CHARACTER', 'Ahri', 'Mage · Assassin', 'Renarde à neuf queues. Très mobile grâce à ses trois ruées ; son charme punit les adversaires mal placés.', '/games/official/league-of-legends/champion-ahri.webp'),
(1, 'CHARACTER', 'Yasuo', 'Combattant · Assassin', 'Disgracié. Il enchaîne les dashs et arrête les projectiles avec son mur de vent.', '/games/official/league-of-legends/champion-yasuo.webp'),
(1, 'CHARACTER', 'Jinx', 'Tireur', 'Gâchette folle. Elle alterne mitrailleuse et lance-roquettes, et accélère à chaque élimination.', '/games/official/league-of-legends/champion-jinx.webp'),
(1, 'CHARACTER', 'Lux', 'Mage · Support', 'Dame de lumière. Elle immobilise deux cibles, protège l''équipe et termine les combats de très loin.', '/games/official/league-of-legends/champion-lux.webp'),
(1, 'CHARACTER', 'Lee Sin', 'Combattant · Assassin', 'Moine aveugle. Jungler de début de partie, il saute de cible en cible et renvoie un ennemi d''un coup de pied.', '/games/official/league-of-legends/champion-leesin.webp'),
(1, 'CHARACTER', 'Garen', 'Combattant · Tank', 'Force de Demacia. Résistant et simple à jouer : idéal pour apprendre la voie du haut.', '/games/official/league-of-legends/champion-garen.webp'),
(1, 'CHARACTER', 'Ashe', 'Tireur · Support', 'Archère de givre. Ses flèches ralentissent et son ultime traverse toute la carte.', '/games/official/league-of-legends/champion-ashe.webp'),
(1, 'CHARACTER', 'Ezreal', 'Tireur · Mage', 'Explorateur prodigue. Il garde ses distances et compte sur la précision de ses sorts.', '/games/official/league-of-legends/champion-ezreal.webp'),
(1, 'CHARACTER', 'Thresh', 'Support · Tank', 'Garde aux chaînes. Il accroche un adversaire et ramène un allié avec sa lanterne.', '/games/official/league-of-legends/champion-thresh.webp'),
(1, 'CHARACTER', 'Akali', 'Assassin', 'Assassine rebelle. Son nuage de fumée la cache pendant qu''elle choisit sa cible.', '/games/official/league-of-legends/champion-akali.webp'),
(1, 'SKIN', 'Ahri popstar', 'Skin de Ahri', 'Apparence officielle : elle change l''aspect du champion, jamais sa puissance.', '/games/official/league-of-legends/skin-ahri-4.webp'),
(1, 'SKIN', 'PROJET : Yasuo', 'Skin de Yasuo', 'Apparence officielle : elle change l''aspect du champion, jamais sa puissance.', '/games/official/league-of-legends/skin-yasuo-2.webp'),
(1, 'SKIN', 'Jinx gardienne des étoiles', 'Skin de Jinx', 'Apparence officielle : elle change l''aspect du champion, jamais sa puissance.', '/games/official/league-of-legends/skin-jinx-4.webp'),
(1, 'SKIN', 'Lux élémentaliste', 'Skin de Lux', 'Apparence officielle : elle change l''aspect du champion, jamais sa puissance.', '/games/official/league-of-legends/skin-lux-7.webp'),
(1, 'SKIN', 'Lee Sin muay thaï', 'Skin de Lee Sin', 'Apparence officielle : elle change l''aspect du champion, jamais sa puissance.', '/games/official/league-of-legends/skin-leesin-4.webp'),
(1, 'SKIN', 'Ezreal Pulsefire', 'Skin de Ezreal', 'Apparence officielle : elle change l''aspect du champion, jamais sa puissance.', '/games/official/league-of-legends/skin-ezreal-5.webp'),
(1, 'SKIN', 'Thresh lune de sang', 'Skin de Thresh', 'Apparence officielle : elle change l''aspect du champion, jamais sa puissance.', '/games/official/league-of-legends/skin-thresh-3.webp'),
(1, 'SKIN', 'PROJET : Ashe', 'Skin de Ashe', 'Apparence officielle : elle change l''aspect du champion, jamais sa puissance.', '/games/official/league-of-legends/skin-ashe-8.webp'),
(1, 'TEAM', 'Bilibili Gaming', 'LPL · Chine', 'Championne du monde 2026 : 3-1 contre Gen.G à New York.', NULL),
(1, 'TEAM', 'Gen.G', 'LCK · Corée du Sud', 'Finaliste des Worlds 2026.', NULL),
(1, 'TEAM', 'T1', 'LCK · Corée du Sud', 'L''équipe de Faker, la plus titrée de l''histoire des Worlds.', NULL),
(1, 'TEAM', 'G2 Esports', 'LEC · Europe', 'Référence européenne, habituée des Worlds.', NULL),
(2, 'CHARACTER', 'Jett', 'Duelliste', 'Elle entre la première : ruées, sauts et couteaux de lancer.', '/games/official/valorant/agent-jett.webp'),
(2, 'CHARACTER', 'Phoenix', 'Duelliste', 'Ses flammes aveuglent l''adversaire et le soignent lui-même.', '/games/official/valorant/agent-phoenix.webp'),
(2, 'CHARACTER', 'Reyna', 'Duelliste', 'Chaque élimination la soigne ou la rend intouchable.', '/games/official/valorant/agent-reyna.webp'),
(2, 'CHARACTER', 'Sage', 'Sentinelle', 'Elle soigne, bloque un passage avec un mur et ranime un coéquipier.', '/games/official/valorant/agent-sage.webp'),
(2, 'CHARACTER', 'Sova', 'Initiateur', 'Sa flèche révèle les positions ennemies avant l''assaut.', '/games/official/valorant/agent-sova.webp'),
(2, 'CHARACTER', 'Omen', 'Contrôleur', 'Il coupe les lignes de vue et se téléporte derrière elles.', '/games/official/valorant/agent-omen.webp'),
(2, 'CHARACTER', 'Killjoy', 'Sentinelle', 'Tourelle et robots surveillent un site pendant qu''elle tient l''autre.', '/games/official/valorant/agent-killjoy.webp'),
(2, 'CHARACTER', 'Viper', 'Contrôleur', 'Son mur toxique partage la carte en deux.', '/games/official/valorant/agent-viper.webp'),
(2, 'CHARACTER', 'Cypher', 'Sentinelle', 'Ses fils pièges et sa caméra annoncent chaque contournement.', '/games/official/valorant/agent-cypher.webp'),
(2, 'CHARACTER', 'Raze', 'Duelliste', 'Grenades et charges explosives pour déloger les défenseurs.', '/games/official/valorant/agent-raze.webp'),
(2, 'SKIN', 'RGX 11z Pro · Vandal', 'Skin d''arme · Vandal', 'Collection officielle RGX 11z Pro. Purement cosmétique.', '/games/official/valorant/skin-vandal-rgx-11z-pro.webp'),
(2, 'SKIN', 'Glitchpop · Vandal', 'Skin d''arme · Vandal', 'Collection officielle Glitchpop. Purement cosmétique.', '/games/official/valorant/skin-vandal-glitchpop.webp'),
(2, 'SKIN', 'Kuronami · Vandal', 'Skin d''arme · Vandal', 'Collection officielle Kuronami. Purement cosmétique.', '/games/official/valorant/skin-vandal-kuronami.webp'),
(2, 'SKIN', 'Ion · Vandal', 'Skin d''arme · Vandal', 'Collection officielle Ion. Purement cosmétique.', '/games/official/valorant/skin-vandal-ion.webp'),
(2, 'SKIN', 'Oni · Phantom', 'Skin d''arme · Phantom', 'Collection officielle Oni. Purement cosmétique.', '/games/official/valorant/skin-phantom-oni.webp'),
(2, 'SKIN', 'Champions 2026 · Phantom', 'Skin d''arme · Phantom', 'Collection officielle Champions 2026. Purement cosmétique.', '/games/official/valorant/skin-phantom-champions-2026.webp'),
(2, 'SKIN', 'Ion · Phantom', 'Skin d''arme · Phantom', 'Collection officielle Ion. Purement cosmétique.', '/games/official/valorant/skin-phantom-ion.webp'),
(2, 'SKIN', 'RGX 11z Pro · Sheriff', 'Skin d''arme · Sheriff', 'Collection officielle RGX 11z Pro. Purement cosmétique.', '/games/official/valorant/skin-sheriff-rgx-11z-pro.webp'),
(2, 'MAP', 'Ascent', 'Carte', 'Deux sites et un milieu ouvert qui décide de la manche.', '/games/official/valorant/map-ascent.webp'),
(2, 'MAP', 'Haven', 'Carte', 'La carte aux trois sites.', '/games/official/valorant/map-haven.webp'),
(2, 'MAP', 'Bind', 'Carte', 'Pas de milieu, mais deux téléporteurs.', '/games/official/valorant/map-bind.webp'),
(2, 'MAP', 'Lotus', 'Carte', 'Trois sites, des portes rotatives.', '/games/official/valorant/map-lotus.webp'),
(2, 'MAP', 'Icebox', 'Carte', 'Verticalité et tyroliennes.', '/games/official/valorant/map-icebox.webp'),
(2, 'MAP', 'Split', 'Carte', 'Des hauteurs à prendre avant les sites.', '/games/official/valorant/map-split.webp'),
(2, 'TEAM', 'LOUD', 'VCT Americas · Brésil', 'Premier double champion du monde (2022 et 2026).', NULL),
(2, 'TEAM', 'Team Vitality', 'VCT EMEA · France', 'Finaliste de Champions 2026.', NULL),
(2, 'TEAM', 'Paper Rex', 'VCT Pacific · Singapour', 'Connue pour son style très agressif.', NULL),
(2, 'TEAM', 'Fnatic', 'VCT EMEA · Royaume-Uni', 'Une des équipes historiques de la scène EMEA.', NULL),
(3, 'SKIN', 'AWP | Dragon Lore', 'Rareté : Secret', 'Finition officielle pour AWP. Purement cosmétique.', '/games/official/counter-strike-2/skin-awp-dragon-lore.webp'),
(3, 'SKIN', 'AK-47 | Redline', 'Rareté : Classifié', 'Finition officielle pour AK-47. Purement cosmétique.', '/games/official/counter-strike-2/skin-ak-47-redline.webp'),
(3, 'SKIN', 'M4A4 | Howl', 'Rareté : Contrebande', 'Finition officielle pour M4A4. Purement cosmétique.', '/games/official/counter-strike-2/skin-m4a4-howl.webp'),
(3, 'SKIN', 'AWP | Asiimov', 'Rareté : Secret', 'Finition officielle pour AWP. Purement cosmétique.', '/games/official/counter-strike-2/skin-awp-asiimov.webp'),
(3, 'SKIN', 'Desert Eagle | Blaze', 'Rareté : Restreint', 'Finition officielle pour Desert Eagle. Purement cosmétique.', '/games/official/counter-strike-2/skin-desert-eagle-blaze.webp'),
(3, 'SKIN', 'AK-47 | Fire Serpent', 'Rareté : Secret', 'Finition officielle pour AK-47. Purement cosmétique.', '/games/official/counter-strike-2/skin-ak-47-fire-serpent.webp'),
(3, 'SKIN', 'M4A1-S | Hyper Beast', 'Rareté : Secret', 'Finition officielle pour M4A1-S. Purement cosmétique.', '/games/official/counter-strike-2/skin-m4a1-s-hyper-beast.webp'),
(3, 'SKIN', 'Glock-18 | Fade', 'Rareté : Restreint', 'Finition officielle pour Glock-18. Purement cosmétique.', '/games/official/counter-strike-2/skin-glock-18-fade.webp'),
(3, 'SKIN', 'USP-S | Kill Confirmed', 'Rareté : Secret', 'Finition officielle pour USP-S. Purement cosmétique.', '/games/official/counter-strike-2/skin-usp-s-kill-confirmed.webp'),
(3, 'SKIN', '★ Karambit | Doppler', 'Rareté : Secret', 'Finition officielle pour Karambit. Purement cosmétique.', '/games/official/counter-strike-2/skin-karambit-doppler.webp'),
(3, 'MAP', 'Mirage', 'Carte', 'Contrôle du milieu et exécutions rapides.', NULL),
(3, 'MAP', 'Inferno', 'Carte', 'Le couloir « banana » décide souvent de la manche.', NULL),
(3, 'MAP', 'Nuke', 'Carte', 'Deux sites superposés.', NULL),
(3, 'MAP', 'Ancient', 'Carte', 'Un temple aux angles serrés.', NULL),
(3, 'MAP', 'Dust II', 'Carte', 'La carte la plus connue du jeu.', NULL),
(3, 'TEAM', 'FURIA', 'Brésil', 'Championne du PGL Major Singapour 2026.', NULL),
(3, 'TEAM', 'Natus Vincere', 'Ukraine', 'Finaliste du Major de Singapour 2026.', NULL),
(3, 'TEAM', 'Team Spirit', 'Russie', 'Vainqueur du tournoi CS2 de l''Esports World Cup 2026.', NULL),
(3, 'TEAM', 'Team Vitality', 'France', 'L''équipe de ZywOo.', NULL),
(4, 'VEHICLE', 'Octane', 'Voiture', 'La voiture la plus jouée en compétition.', NULL),
(4, 'VEHICLE', 'Dominus', 'Voiture', 'Longue et plate, appréciée pour les tirs puissants.', NULL),
(4, 'VEHICLE', 'Fennec', 'Voiture', 'Mêmes dimensions de collision que l''Octane, silhouette plus carrée.', NULL),
(4, 'VEHICLE', 'Breakout', 'Voiture', 'Très basse, un choix de spécialiste.', NULL),
(4, 'TEAM', 'Team Falcons', 'Arabie saoudite', 'Championne du monde RLCS 2026, premier titre mondial de la région MENA.', NULL),
(4, 'TEAM', 'Spacestation Gaming', 'États-Unis', 'Finaliste des RLCS 2026.', NULL),
(4, 'TEAM', 'Karmine Corp', 'France', 'Un des publics les plus bruyants du circuit.', NULL),
(5, 'SKIN', 'Peely', 'Tenue · Épique', 'Tenue officielle apparue au chapitre 1, saison 8.', '/games/official/fortnite/skin-peely.webp'),
(5, 'SKIN', 'Drift', 'Tenue · Légendaire', 'Tenue officielle apparue au chapitre 1, saison 5.', '/games/official/fortnite/skin-drift.webp'),
(5, 'SKIN', 'Omega', 'Tenue · Légendaire', 'Tenue officielle apparue au chapitre 1, saison 4.', '/games/official/fortnite/skin-omega.webp'),
(5, 'SKIN', 'The Reaper', 'Tenue · Légendaire', 'Tenue officielle apparue au chapitre 1, saison 3.', '/games/official/fortnite/skin-the-reaper.webp'),
(5, 'SKIN', 'Midas', 'Tenue · Légendaire', 'Tenue officielle apparue au chapitre 2, saison 2.', '/games/official/fortnite/skin-midas.webp'),
(5, 'SKIN', 'Catalyst', 'Tenue · Légendaire', 'Tenue officielle apparue au chapitre 1, saison X.', '/games/official/fortnite/skin-catalyst.webp'),
(5, 'SKIN', 'Brite Bomber', 'Tenue · Rare', 'Tenue officielle apparue au chapitre 1, saison 1.', '/games/official/fortnite/skin-brite-bomber.webp'),
(5, 'SKIN', 'Black Knight', 'Tenue · Légendaire', 'Tenue officielle apparue au chapitre 1, saison 2.', '/games/official/fortnite/skin-black-knight.webp'),
(5, 'SKIN', 'Raven', 'Tenue · Légendaire', 'Tenue officielle apparue au chapitre 1, saison 3.', '/games/official/fortnite/skin-raven.webp'),
(5, 'SKIN', 'Lynx', 'Tenue · Légendaire', 'Tenue officielle apparue au chapitre 1, saison 7.', '/games/official/fortnite/skin-lynx.webp'),
(5, 'SKIN', 'Meowscles', 'Tenue · Épique', 'Tenue officielle apparue au chapitre 2, saison 2.', '/games/official/fortnite/skin-meowscles.webp'),
(5, 'MODE', 'Battle Royale', 'Mode de jeu', 'Le mode classique, avec construction.', NULL),
(5, 'MODE', 'Zéro construction', 'Mode de jeu', 'Sans murs ni rampes : placement et tir.', NULL),
(5, 'MODE', 'Rocket Racing', 'Mode de jeu', 'Courses de voitures.', NULL),
(5, 'MODE', 'LEGO Fortnite', 'Mode de jeu', 'Survie et construction en coopération.', NULL),
(6, 'CHARACTER', 'Captain Price', 'Force opérationnelle 141', 'Le capitaine de la série Modern Warfare.', NULL),
(6, 'CHARACTER', 'Ghost', 'Force opérationnelle 141', 'Simon Riley, reconnaissable à son masque.', NULL),
(6, 'CHARACTER', 'Soap MacTavish', 'Force opérationnelle 141', 'Expert en démolition.', NULL),
(6, 'CHARACTER', 'Alex Mason', 'Black Ops', 'Protagoniste du premier Black Ops.', NULL),
(6, 'MODE', 'Point stratégique', 'Mode de jeu', 'Tenir une zone qui change de place.', NULL),
(6, 'MODE', 'Recherche et destruction', 'Mode de jeu', 'Une vie par manche, une bombe à poser.', NULL),
(6, 'MODE', 'Warzone', 'Mode de jeu', 'Battle royale gratuit.', NULL),
(6, 'TEAM', 'OpTic Texas', 'Call of Duty League · États-Unis', 'Une des marques les plus suivies de la scène CoD.', NULL),
(7, 'CHARACTER', 'Michael De Santa', 'Le planificateur', 'Ancien braqueur à la retraite. Sa capacité ralentit le temps en tirant.', NULL),
(7, 'CHARACTER', 'Franklin Clinton', 'Le pilote', 'Le meilleur volant des trois. Sa capacité ralentit le temps en conduisant.', NULL),
(7, 'CHARACTER', 'Trevor Philips', 'Le chaos', 'Ancien pilote militaire. Sa capacité augmente ses dégâts.', NULL),
(7, 'MODE', 'Braquages', 'GTA Online', 'Des missions à quatre, chacun son rôle.', NULL),
(7, 'MODE', 'Courses', 'GTA Online', 'Circuits de Rockstar et de la communauté.', NULL),
(7, 'MODE', 'Règlement de comptes', 'GTA Online', 'Des affrontements par équipes.', NULL),
(8, 'MODE', 'Football Ultimate Team', 'Mode de jeu', 'Compose un effectif à partir de cartes de joueurs.', NULL),
(8, 'MODE', 'Clubs', 'Mode de jeu', 'Un joueur par personne, jusqu''à onze amis.', NULL),
(8, 'MODE', 'Carrière', 'Mode de jeu', 'Entraîneur ou joueur, saison après saison.', NULL),
(9, 'CHARACTER', 'Axe', 'Initiateur · Résistant', 'Il force ses adversaires à l''attaquer.', '/games/official/dota-2/hero-axe.webp'),
(9, 'CHARACTER', 'Pudge', 'Contrôle · Résistant', 'Son crochet ramène une cible isolée.', '/games/official/dota-2/hero-pudge.webp'),
(9, 'CHARACTER', 'Invoker', 'Mage · Soutien offensif', 'Dix sorts à composer avec trois éléments.', '/games/official/dota-2/hero-invoker.webp'),
(9, 'CHARACTER', 'Juggernaut', 'Porteur', 'Intouchable pendant sa tempête de lames.', '/games/official/dota-2/hero-juggernaut.webp'),
(9, 'CHARACTER', 'Crystal Maiden', 'Soutien', 'Elle gèle ses cibles et rend du mana à l''équipe.', '/games/official/dota-2/hero-crystal_maiden.webp'),
(9, 'CHARACTER', 'Anti-Mage', 'Porteur · Mobile', 'Il brûle le mana et devient dangereux en fin de partie.', '/games/official/dota-2/hero-antimage.webp'),
(9, 'CHARACTER', 'Phantom Assassin', 'Porteuse', 'Ses coups critiques terminent les combats.', '/games/official/dota-2/hero-phantom_assassin.webp'),
(9, 'CHARACTER', 'Lina', 'Mage', 'Des dégâts de feu très rapides.', '/games/official/dota-2/hero-lina.webp'),
(9, 'TEAM', 'Team Spirit', 'Russie', 'Première équipe à gagner trois fois The International (2021, 2023, 2026).', NULL),
(9, 'TEAM', 'Team Falcons', 'Arabie saoudite', 'Une des grandes équipes du circuit international.', NULL),
(9, 'TEAM', 'Tundra Esports', 'Royaume-Uni', 'Championne de The International 2022.', NULL),
(10, 'CHARACTER', 'Ash', 'Attaque · FBI SWAT', 'Elle ouvre les murs à distance.', NULL),
(10, 'CHARACTER', 'Thermite', 'Attaque · FBI SWAT', 'Il perce les murs renforcés.', NULL),
(10, 'CHARACTER', 'Sledge', 'Attaque · SAS', 'Une masse pour créer ses propres passages.', NULL),
(10, 'CHARACTER', 'Mute', 'Défense · SAS', 'Ses brouilleurs bloquent drones et charges.', NULL),
(10, 'CHARACTER', 'Jäger', 'Défense · GSG 9', 'Ses systèmes interceptent les grenades.', NULL),
(10, 'CHARACTER', 'Rook', 'Défense · GIGN', 'Il distribue des plaques de protection à son équipe.', NULL);

-- Actualités : résultats vérifiés dans la source indiquée. Guides : rédigés par l'équipe.
INSERT INTO articles (kind, game_id, title, summary, body, source_name, source_url, published_at) VALUES
('NEWS', 7, 'GTA VI signe le plus gros lancement du divertissement', 'Take-Two annonce 3,79 milliards de dollars de ventes à la fin du premier jour.', 'Sorti le 19 novembre 2026, Grand Theft Auto VI a généré 3,79 milliards de dollars de ventes au détail dans le monde à la fin de sa journée de lancement, précommandes comprises, selon les estimations de Take-Two. L''éditeur parle d''un record pour le divertissement, tous supports confondus.

Le jeu s''était déjà vendu à 32,5 millions d''exemplaires avant sa sortie. Ces chiffres viennent de l''entreprise et n''ont pas été audités.

Sur NexusPlay, les tournois continuent sur GTA V et GTA Online.', 'Anadolu Agency', 'https://aa.com.tr/en/science-technology/grand-theft-auto-6-breaks-entertainment-launch-record-with-379b-in-first-day-sales/4134139', '2026-11-20 12:00:00'),
('NEWS', 3, 'CS2 : FURIA remporte le Major de Singapour', 'Les Brésiliens battent Natus Vincere 3-1 et soulèvent le trophée.', 'FURIA a battu Natus Vincere 3-1 en finale du PGL Major Singapour 2026, le 13 décembre.

molodoy est élu meilleur joueur du tournoi. FalleN, lui, soulève son troisième Major.', 'Dot Esports', 'https://dotesports.com/counter-strike/news/furia-win-pgl-cs2-major-singapore-2026', '2026-12-13 20:00:00'),
('NEWS', 1, 'Worlds 2026 : Bilibili Gaming champion du monde', 'BLG bat Gen.G 3-1 à New York et remporte sa première Coupe des Invocateurs.', 'Bilibili Gaming a remporté le championnat du monde 2026 de League of Legends en battant Gen.G 3-1 au Barclays Center de Brooklyn.

L''équipe chinoise a éliminé les quatre représentants coréens pendant le tournoi. La Chine n''avait plus gagné les Worlds depuis 2021.', 'Esports Insider', 'https://esportsinsider.com/2026/11/bilibili-gaming-beat-all-four-lck-teams-to-win-worlds-2026-and-end-korean-title-run', '2026-11-15 10:00:00'),
('NEWS', 2, 'VALORANT Champions 2026 : LOUD, premier double champion', 'Les Brésiliens battent Team Vitality 3-1 à Shanghai.', 'LOUD a gagné VALORANT Champions 2026 face à Team Vitality, 3-1, le 18 octobre à Shanghai. Déjà titrée en 2022, l''équipe devient la première à remporter deux fois le championnat du monde.

Les cartes : Summit 13-11, Lotus 8-13, Sunset 13-5 et Haven 13-10. Le meneur de jeu erde est élu meilleur joueur du tournoi.', 'Dot Esports', 'https://dotesports.com/valorant/news/vct-champions-2026-grand-finals', '2026-10-18 18:00:00'),
('NEWS', 5, 'FNCS 2026 : Pixie et SwizzY champions du monde', 'Deux points d''écart à l''arrivée, à Anvers.', 'Pixie et SwizzY ont gagné le championnat du monde FNCS 2026 en duo, les 26 et 27 septembre à Anvers. Ils terminent avec 525 points, deux de plus que Shxrk et t3eny.

SwizzY, déjà vainqueur en 2025, est le premier joueur à gagner deux éditions de suite.', 'Insider Gaming', 'https://insider-gaming.com/fortnite-global-championship-winners/', '2026-09-27 21:00:00'),
('NEWS', 4, 'RLCS 2026 : un premier titre mondial pour la région MENA', 'Team Falcons balaie Spacestation Gaming 4-0 à Fort Worth.', 'Team Falcons a gagné le championnat du monde RLCS 2026 en battant Spacestation Gaming 4-0, le 20 septembre au Texas.

C''est la première équipe du Moyen-Orient et d''Afrique du Nord championne du monde de Rocket League. Kiileerrz est élu meilleur joueur du tournoi.', 'Strafe', 'https://strafe.com/news/read/team-falcons-sweep-spacestation-gaming-to-win-rlcs-2026-world-championship', '2026-09-20 22:00:00'),
('NEWS', 9, 'The International 2026 : Team Spirit, trois fois champion', 'Menée 0-2, l''équipe renverse Team Vision 3-2 à Shanghai.', 'Team Spirit a battu Team Vision 3-2 en finale de The International 2026, le 23 août à Shanghai, après avoir perdu les deux premières parties.

Aucune équipe n''avait encore gagné trois fois le championnat du monde de Dota 2. Yatoro et Collapse étaient déjà là en 2021 et en 2023.', 'Dot Esports', 'https://dotesports.com/dota-2/news/team-spirit-champions-ti-2026', '2026-08-23 18:00:00'),
('NEWS', NULL, 'Esports World Cup 2026 : AG.AL sacré club de l''année à Paris', 'Sept semaines, 25 tournois, et la fin du règne de Team Falcons.', 'Le club chinois AG.AL a remporté le championnat des clubs de l''Esports World Cup 2026 et ses 7 millions de dollars. L''événement, disputé à Paris, a réuni plus de 2 000 joueurs et 200 clubs en sept semaines.

Team Falcons, vainqueur des deux éditions précédentes, termine deuxième.', 'Esports World Cup', 'https://www.esportsworldcup.com/en/press-releases/agal-crowned-ewc26-club-champion', '2026-08-24 12:00:00'),
('GUIDE', 1, 'League of Legends : gagner sa voie sans mourir', 'Trois habitudes pour les dix premières minutes.', '## Compter les sbires
Le dernier coup sur un sbire rapporte l''or. Vise six ou sept sbires par minute avant de chercher les éliminations.

## Placer ses balises
Pose une balise dans la rivière vers la troisième minute : c''est le moment où le jungler adverse finit son premier parcours.

## Reculer au bon moment
Pousse la vague jusqu''à la tourelle adverse, puis rentre à la base. Tu perds moins d''expérience qu''en rentrant au milieu d''un échange.', 'NexusPlay', NULL, '2026-12-10 09:00:00'),
('GUIDE', 2, 'VALORANT : bien dépenser son argent', 'Acheter, économiser ou forcer : la règle simple.', '## Décider à cinq
Une équipe où deux joueurs achètent et trois économisent n''a ni armes ni argent. Annonce ton choix avant la fin de la phase d''achat.

## Penser à la manche suivante
Si tu ne peux pas acheter un fusil, une armure et tes compétences, économise. Garde de quoi acheter à la manche d''après.

## Récupérer les armes
Une arme ramassée est une arme gratuite. En fin de manche perdue, sauve ton fusil plutôt que de tenter l''impossible.', 'NexusPlay', NULL, '2026-12-11 09:00:00'),
('GUIDE', 3, 'Counter-Strike 2 : contrôler le recul', 'Une routine de dix minutes avant chaque session.', '## Commencer par les rafales courtes
Deux ou trois balles, puis une pause. Cela suffit à moyenne distance et reste précis.

## Tirer vers le bas
Le canon monte : descends la souris pendant la rafale. Entraîne-toi contre un mur jusqu''à obtenir un groupe serré.

## S''arrêter avant de tirer
Appuie brièvement sur la direction opposée pour stopper ton personnage. Un tir en mouvement part presque au hasard.', 'NexusPlay', NULL, '2026-12-12 09:00:00'),
('GUIDE', 4, 'Rocket League : comprendre la rotation', 'Ne plus être deux sur le ballon.', '## Un joueur attaque
Le premier joueur met la pression. Les deux autres ne le suivent pas : ils lisent la suite.

## Un joueur soutient
Le deuxième attend à une longueur de terrain, prêt pour la passe ou le contre.

## Un joueur protège
Le troisième garde le but. Après ton action, repars vers l''arrière par le côté opposé au ballon et prends cette place.', 'NexusPlay', NULL, '2026-12-13 09:00:00'),
('GUIDE', 5, 'Fortnite : survivre jusqu''à la dernière zone', 'Le placement avant les éliminations.', '## Choisir son atterrissage
Un lieu calme avec deux coffres vaut mieux qu''une ville pleine de joueurs quand tu cherches des points de placement.

## Bouger tôt
Pars vers la zone avant qu''elle ne se referme. Arriver en premier, c''est choisir la hauteur et la couverture.

## Garder des ressources
Entre dans la dernière zone avec des soins et des matériaux. Les combats inutiles coûtent plus qu''ils ne rapportent.', 'NexusPlay', NULL, '2026-12-14 09:00:00'),
('GUIDE', 6, 'Call of Duty : jouer l''objectif', 'Pourquoi ton ratio ne gagne pas la partie.', '## Tourner avant les autres
Sur Point stratégique, pars vers la zone suivante une quinzaine de secondes avant le changement.

## Bloquer les réapparitions
Un joueur placé sur le chemin des adversaires rapporte plus qu''un quatrième joueur dans la zone.

## Annoncer simplement
Position, nombre d''adversaires, dégâts infligés. Une phrase suffit.', 'NexusPlay', NULL, '2026-12-15 09:00:00'),
('GUIDE', 8, 'EA SPORTS FC : défendre sans se jeter', 'La patience ferme les espaces.', '## Contenir
Garde ton défenseur entre le ballon et le but. Laisse l''adversaire faire la première erreur.

## Utiliser le milieu
Contrôle un milieu défensif plutôt qu''un défenseur central : ta ligne reste en place.

## Tacler en dernier
Un tacle manqué ouvre le but. Attends une touche de balle trop longue.', 'NexusPlay', NULL, '2026-12-16 09:00:00'),
('GUIDE', NULL, 'Préparer son premier tournoi sur NexusPlay', 'De l''inscription au premier match.', '## Compléter son profil
Ajoute un avatar et une courte présentation : les organisateurs et les recruteurs les consultent.

## S''inscrire
Ouvre un tournoi au statut Ouvert et clique sur « S''inscrire ». Tu reçois une notification quand il va commencer.

## Lire son arbre
Le placement dépend de ton classement ELO. Chaque victoire rapporte des points de classement et 50 coins à dépenser dans la boutique.', 'NexusPlay', NULL, '2026-12-17 09:00:00');

