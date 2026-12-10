package com.example.vetcard.data;

public final class VetCardContract {

    public static final String DATABASE_NAME = "vetcard.db";
    public static final int DATABASE_VERSION = 5;

    private VetCardContract() {
    }

    public static final class PetEntry {
        public static final String TABLE_NAME = "pets";
        public static final String COL_ID = "id";
        public static final String COL_NOME = "nome";
        public static final String COL_ESPECIE_RACA = "especie_raca";
        public static final String COL_CODIGO_CHIP = "codigo_chip";
        public static final String COL_FOTO_PATH = "foto_path";
        public static final String COL_PESO_KG = "peso_kg";

        public static final String SQL_CREATE =
                "CREATE TABLE " + TABLE_NAME + " (" +
                        COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        COL_NOME + " TEXT NOT NULL, " +
                        COL_ESPECIE_RACA + " TEXT NOT NULL, " +
                        COL_CODIGO_CHIP + " TEXT, " +
                        COL_FOTO_PATH + " TEXT, " +
                        COL_PESO_KG + " REAL" +
                        ");";

        public static final String SQL_INDEX_NOME =
                "CREATE INDEX idx_pets_nome ON " + TABLE_NAME + "(" + COL_NOME + " COLLATE NOCASE);";
    }

    public static final class VacinaEntry {
        public static final String TABLE_NAME = "vacinas";
        public static final String COL_ID = "id";
        public static final String COL_PET_ID = "pet_id";
        public static final String COL_NOME_VACINA = "nome_vacina";
        public static final String COL_DATA_APLICACAO = "data_aplicacao";
        public static final String COL_DATA_REFORCO = "data_reforco";
        public static final String COL_LOTE_CLINICA = "lote_clinica";
        public static final String COL_ATIVA = "ativa";

        public static final String SQL_CREATE =
                "CREATE TABLE " + TABLE_NAME + " (" +
                        COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                        COL_PET_ID + " INTEGER NOT NULL, " +
                        COL_NOME_VACINA + " TEXT NOT NULL, " +
                        COL_DATA_APLICACAO + " TEXT NOT NULL, " +
                        COL_DATA_REFORCO + " TEXT NOT NULL, " +
                        COL_LOTE_CLINICA + " TEXT, " +
                        COL_ATIVA + " INTEGER NOT NULL DEFAULT 1, " +
                        "FOREIGN KEY(" + COL_PET_ID + ") REFERENCES " +
                        PetEntry.TABLE_NAME + "(" + PetEntry.COL_ID + ") ON DELETE CASCADE" +
                        ");";

        public static final String SQL_INDEX_PET =
                "CREATE INDEX idx_vacinas_pet_id ON " + TABLE_NAME + "(" + COL_PET_ID + ");";

        public static final String SQL_INDEX_REFORCO =
                "CREATE INDEX idx_vacinas_reforco ON " + TABLE_NAME + "(" + COL_DATA_REFORCO + ");";

        public static final String SQL_INDEX_ATIVA =
                "CREATE INDEX idx_vacinas_ativa ON " + TABLE_NAME + "(" + COL_ATIVA + ");";
    }
}