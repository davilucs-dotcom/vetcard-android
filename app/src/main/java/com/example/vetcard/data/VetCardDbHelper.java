package com.example.vetcard.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class VetCardDbHelper extends SQLiteOpenHelper {

    private static volatile VetCardDbHelper instance;

    private VetCardDbHelper(Context context) {
        super(context.getApplicationContext(), VetCardContract.DATABASE_NAME, null, VetCardContract.DATABASE_VERSION);
    }

    public static VetCardDbHelper getInstance(Context context) {
        if (instance == null) {
            synchronized (VetCardDbHelper.class) {
                if (instance == null) {
                    instance = new VetCardDbHelper(context);
                }
            }
        }
        return instance;
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(VetCardContract.PetEntry.SQL_CREATE);
        db.execSQL(VetCardContract.PetEntry.SQL_INDEX_NOME);
        db.execSQL(VetCardContract.VacinaEntry.SQL_CREATE);
        db.execSQL(VetCardContract.VacinaEntry.SQL_INDEX_PET);
        db.execSQL(VetCardContract.VacinaEntry.SQL_INDEX_REFORCO);
        db.execSQL(VetCardContract.VacinaEntry.SQL_INDEX_ATIVA);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + VetCardContract.PetEntry.TABLE_NAME
                    + " ADD COLUMN " + VetCardContract.PetEntry.COL_FOTO_PATH + " TEXT;");
        }
        if (oldVersion < 3) {
            migrarParaV3RemoverUniqueChip(db);
        }
        if (oldVersion < 4) {
            db.execSQL("ALTER TABLE " + VetCardContract.PetEntry.TABLE_NAME
                    + " ADD COLUMN " + VetCardContract.PetEntry.COL_PESO_KG + " REAL;");
        }
        if (oldVersion < 5) {
            db.execSQL("ALTER TABLE " + VetCardContract.VacinaEntry.TABLE_NAME
                    + " ADD COLUMN " + VetCardContract.VacinaEntry.COL_ATIVA + " INTEGER NOT NULL DEFAULT 1;");
            db.execSQL(VetCardContract.VacinaEntry.SQL_INDEX_ATIVA);
        }
    }

    private void migrarParaV3RemoverUniqueChip(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE vacinas_backup AS SELECT " +
                VetCardContract.VacinaEntry.COL_ID + ", " +
                VetCardContract.VacinaEntry.COL_PET_ID + ", " +
                VetCardContract.VacinaEntry.COL_NOME_VACINA + ", " +
                VetCardContract.VacinaEntry.COL_DATA_APLICACAO + ", " +
                VetCardContract.VacinaEntry.COL_DATA_REFORCO + ", " +
                VetCardContract.VacinaEntry.COL_LOTE_CLINICA +
                " FROM " + VetCardContract.VacinaEntry.TABLE_NAME + ";");
        db.execSQL("DROP TABLE " + VetCardContract.VacinaEntry.TABLE_NAME + ";");

        db.execSQL("CREATE TABLE pets_new (" +
                VetCardContract.PetEntry.COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                VetCardContract.PetEntry.COL_NOME + " TEXT NOT NULL, " +
                VetCardContract.PetEntry.COL_ESPECIE_RACA + " TEXT NOT NULL, " +
                VetCardContract.PetEntry.COL_CODIGO_CHIP + " TEXT, " +
                VetCardContract.PetEntry.COL_FOTO_PATH + " TEXT" +
                ");");
        db.execSQL("INSERT INTO pets_new (" +
                VetCardContract.PetEntry.COL_ID + ", " +
                VetCardContract.PetEntry.COL_NOME + ", " +
                VetCardContract.PetEntry.COL_ESPECIE_RACA + ", " +
                VetCardContract.PetEntry.COL_CODIGO_CHIP + ", " +
                VetCardContract.PetEntry.COL_FOTO_PATH +
                ") SELECT " +
                VetCardContract.PetEntry.COL_ID + ", " +
                VetCardContract.PetEntry.COL_NOME + ", " +
                VetCardContract.PetEntry.COL_ESPECIE_RACA + ", " +
                VetCardContract.PetEntry.COL_CODIGO_CHIP + ", " +
                VetCardContract.PetEntry.COL_FOTO_PATH +
                " FROM " + VetCardContract.PetEntry.TABLE_NAME + ";");
        db.execSQL("DROP TABLE " + VetCardContract.PetEntry.TABLE_NAME + ";");
        db.execSQL("ALTER TABLE pets_new RENAME TO " + VetCardContract.PetEntry.TABLE_NAME + ";");
        db.execSQL(VetCardContract.PetEntry.SQL_INDEX_NOME);

        db.execSQL(VetCardContract.VacinaEntry.SQL_CREATE);
        db.execSQL("INSERT INTO " + VetCardContract.VacinaEntry.TABLE_NAME + " (" +
                VetCardContract.VacinaEntry.COL_ID + ", " +
                VetCardContract.VacinaEntry.COL_PET_ID + ", " +
                VetCardContract.VacinaEntry.COL_NOME_VACINA + ", " +
                VetCardContract.VacinaEntry.COL_DATA_APLICACAO + ", " +
                VetCardContract.VacinaEntry.COL_DATA_REFORCO + ", " +
                VetCardContract.VacinaEntry.COL_LOTE_CLINICA +
                ") SELECT " +
                VetCardContract.VacinaEntry.COL_ID + ", " +
                VetCardContract.VacinaEntry.COL_PET_ID + ", " +
                VetCardContract.VacinaEntry.COL_NOME_VACINA + ", " +
                VetCardContract.VacinaEntry.COL_DATA_APLICACAO + ", " +
                VetCardContract.VacinaEntry.COL_DATA_REFORCO + ", " +
                VetCardContract.VacinaEntry.COL_LOTE_CLINICA +
                " FROM vacinas_backup;");
        db.execSQL("DROP TABLE vacinas_backup;");
        db.execSQL(VetCardContract.VacinaEntry.SQL_INDEX_PET);
        db.execSQL(VetCardContract.VacinaEntry.SQL_INDEX_REFORCO);
    }
}