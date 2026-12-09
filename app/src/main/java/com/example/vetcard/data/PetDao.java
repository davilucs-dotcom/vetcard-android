package com.example.vetcard.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.vetcard.data.VetCardContract.PetEntry;
import com.example.vetcard.model.Pet;

import java.util.ArrayList;
import java.util.List;

public class PetDao {

    private final VetCardDbHelper dbHelper;

    public PetDao(Context context) {
        this.dbHelper = VetCardDbHelper.getInstance(context);
    }

    public long buscarOuCriar(String nome, String especieRaca, String codigoChip) {
        String nomeLimpo = nome.trim();
        String especieLimpa = especieRaca.trim();
        String chipLimpo = (codigoChip != null && !codigoChip.trim().isEmpty()) ? codigoChip.trim() : null;

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String sql = "SELECT " + PetEntry.COL_ID + " FROM " + PetEntry.TABLE_NAME +
                " WHERE LOWER(" + PetEntry.COL_NOME + ") = LOWER(?) LIMIT 1";

        try (Cursor c = db.rawQuery(sql, new String[]{nomeLimpo})) {
            if (c.moveToFirst()) {
                long petId = c.getLong(c.getColumnIndexOrThrow(PetEntry.COL_ID));
                ContentValues cv = new ContentValues();
                cv.put(PetEntry.COL_ESPECIE_RACA, especieLimpa);
                if (chipLimpo != null) {
                    cv.put(PetEntry.COL_CODIGO_CHIP, chipLimpo);
                }
                db.update(PetEntry.TABLE_NAME, cv, PetEntry.COL_ID + " = ?", new String[]{String.valueOf(petId)});
                return petId;
            }
        }

        ContentValues cv = new ContentValues();
        cv.put(PetEntry.COL_NOME, nomeLimpo);
        cv.put(PetEntry.COL_ESPECIE_RACA, especieLimpa);
        if (chipLimpo != null) {
            cv.put(PetEntry.COL_CODIGO_CHIP, chipLimpo);
        } else {
            cv.putNull(PetEntry.COL_CODIGO_CHIP);
        }
        return db.insertOrThrow(PetEntry.TABLE_NAME, null, cv);
    }

    public List<Pet> listarTodos() {
        List<Pet> lista = new ArrayList<>();
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT * FROM " + PetEntry.TABLE_NAME +
                " ORDER BY " + PetEntry.COL_NOME + " COLLATE NOCASE ASC";

        try (Cursor c = db.rawQuery(sql, null)) {
            int idxId = c.getColumnIndexOrThrow(PetEntry.COL_ID);
            int idxNome = c.getColumnIndexOrThrow(PetEntry.COL_NOME);
            int idxEspecie = c.getColumnIndexOrThrow(PetEntry.COL_ESPECIE_RACA);
            int idxChip = c.getColumnIndexOrThrow(PetEntry.COL_CODIGO_CHIP);

            while (c.moveToNext()) {
                Pet pet = new Pet();
                pet.setId(c.getLong(idxId));
                pet.setNome(c.getString(idxNome));
                pet.setEspecieRaca(c.getString(idxEspecie));
                pet.setCodigoChip(c.getString(idxChip));
                lista.add(pet);
            }
        }
        return lista;
    }
}
