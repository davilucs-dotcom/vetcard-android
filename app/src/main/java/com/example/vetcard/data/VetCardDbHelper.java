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
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + VetCardContract.PetEntry.TABLE_NAME
                    + " ADD COLUMN " + VetCardContract.PetEntry.COL_FOTO_PATH + " TEXT;");
        }
    }
}