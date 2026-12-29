from datetime import datetime, timezone

from sqlalchemy import JSON, Boolean, DateTime, Integer, String, create_engine
from sqlalchemy.orm import DeclarativeBase, Mapped, Session, mapped_column, sessionmaker

from .config import DATABASE_URL


class Base(DeclarativeBase):
    pass


class Organisation(Base):
    __tablename__ = "organisations"
    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    name: Mapped[str] = mapped_column(String(80), unique=True)
    city: Mapped[str] = mapped_column(String(60))
    game_id: Mapped[int] = mapped_column(Integer)
    target_elo: Mapped[int] = mapped_column(Integer)  # niveau recherché
    min_matches: Mapped[int] = mapped_column(Integer)  # expérience attendue
    min_win_rate: Mapped[int] = mapped_column(Integer)  # en %
    description: Mapped[str] = mapped_column(String(300), default="")


class TrainingPlan(Base):
    __tablename__ = "training_plans"
    id: Mapped[int] = mapped_column(Integer, primary_key=True)
    player_id: Mapped[str] = mapped_column(String(64), index=True)
    player_name: Mapped[str] = mapped_column(String(120))
    game_id: Mapped[int] = mapped_column(Integer)
    content: Mapped[dict] = mapped_column(JSON)
    outdated: Mapped[bool] = mapped_column(Boolean, default=False)  # un match a été joué depuis
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), default=lambda: datetime.now(timezone.utc))


engine = create_engine(DATABASE_URL, pool_pre_ping=True)
SessionLocal = sessionmaker(engine, expire_on_commit=False)


def get_db():
    with SessionLocal() as session:
        yield session


SEED = [
    ("Carthage Wolves", "Tunis", 1, 1060, 6, 60, "Élite compétitive, vise les finales nationales."),
    ("Sfax Titans", "Sfax", 1, 1020, 4, 50, "Équipe en progression, recrute des joueurs réguliers."),
    ("Sousse Phoenix", "Sousse", 2, 1040, 5, 55, "Jeu agressif, forte culture d'entraînement."),
    ("Bizerte Sharks", "Bizerte", 2, 990, 2, 35, "Académie ouverte aux débutants motivés."),
    ("Djerba Falcons", "Djerba", 3, 1050, 5, 60, "Roster ambitieux sur la scène régionale."),
    ("Kairouan Guardians", "Kairouan", 3, 1000, 3, 40, "Collectif patient, mise sur la formation."),
    ("Monastir Vipers", "Monastir", 4, 1030, 4, 50, "Petit effectif très actif."),
    ("Nabeul Rising", "Nabeul", 4, 985, 1, 25, "Tremplin pour les nouveaux joueurs."),
    ("Hammamet Storm", "Hammamet", 5, 1010, 3, 45, "Duos Fortnite, préparation des finales en ligne."),
    ("Sahel Gaming", "Sousse", 6, 1020, 3, 50, "Structure du Sahel, équipe Call of Duty en salle."),
    ("Tozeur Racing Crew", "Tozeur", 7, 1000, 2, 40, "Pilotes de GTA Online, courses chaque week-end."),
    ("Carthage Eagles", "Tunis", 8, 1020, 3, 50, "Joueurs EA SPORTS FC en un contre un."),
    ("Zarzis Ancients", "Zarzis", 9, 1000, 2, 40, "Jeune équipe Dota 2, place aux supports."),
    ("Medina Esports", "Tunis", 10, 1010, 2, 45, "Rainbow Six Siege, travail des sites en défense."),
]


def init_db():
    Base.metadata.create_all(engine)
    with SessionLocal() as s:
        if s.query(Organisation).count() == 0:
            for n, c, g, elo, m, w, d in SEED:
                s.add(Organisation(name=n, city=c, game_id=g, target_elo=elo, min_matches=m, min_win_rate=w, description=d))
            s.commit()
