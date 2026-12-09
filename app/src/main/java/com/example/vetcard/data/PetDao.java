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
        return buscarOuCriar(nome, especieRaca, codigoChip, null);
    }

    public long buscarOuCriar(String nome, String especieRaca, String codigoChip, String fotoPath) {
        String nomeLimpo = nome.trim();
        String especieLimpa = especieRaca.trim();
        String chipLimpo = (codigoChip != null && !codigoChip.trim().isEmpty()) ? codigoChip.trim() : null;
        String fotoLimpa = (fotoPath != null && !fotoPath.trim().isEmpty()) ? fotoPath.trim() : null;

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        if (chipLimpo != null) {
            String sqlChip = "SELECT " + PetEntry.COL_ID + " FROM " + PetEntry.TABLE_NAME +
                    " WHERE " + PetEntry.COL_CODIGO_CHIP + " = ? LIMIT 1";
            try (Cursor c = db.rawQuery(sqlChip, new String[]{chipLimpo})) {
                if (c.moveToFirst()) {
                    long petId = c.getLong(c.getColumnIndexOrThrow(PetEntry.COL_ID));
                    atualizarDadosPet(db, petId, nomeLimpo, especieLimpa, chipLimpo, fotoLimpa);
                    return petId;
                }
            }
        }

        String sql = "SELECT " + PetEntry.COL_ID + " FROM " + PetEntry.TABLE_NAME +
                " WHERE LOWER(" + PetEntry.COL_NOME + ") = LOWER(?) AND LOWER(" +
                PetEntry.COL_ESPECIE_RACA + ") = LOWER(?) LIMIT 1";

        try (Cursor c = db.rawQuery(sql, new String[]{nomeLimpo, especieLimpa})) {
            if (c.moveToFirst()) {
                long petId = c.getLong(c.getColumnIndexOrThrow(PetEntry.COL_ID));
                atualizarDadosPet(db, petId, nomeLimpo, especieLimpa, chipLimpo, fotoLimpa);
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
        if (fotoLimpa != null) {
            cv.put(PetEntry.COL_FOTO_PATH, fotoLimpa);
        } else {
            cv.putNull(PetEntry.COL_FOTO_PATH);
        }
        return db.insertOrThrow(PetEntry.TABLE_NAME, null, cv);
    }

    private void atualizarDadosPet(SQLiteDatabase db, long petId, String nome, String especieRaca,
                                   String chip, String fotoPath) {
        ContentValues cv = new ContentValues();
        cv.put(PetEntry.COL_NOME, nome);
        cv.put(PetEntry.COL_ESPECIE_RACA, especieRaca);
        if (chip != null) {
            cv.put(PetEntry.COL_CODIGO_CHIP, chip);
        }
        if (fotoPath != null) {
            cv.put(PetEntry.COL_FOTO_PATH, fotoPath);
        }
        db.update(PetEntry.TABLE_NAME, cv, PetEntry.COL_ID + " = ?",
                new String[]{String.valueOf(petId)});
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
            int idxFoto = c.getColumnIndex(PetEntry.COL_FOTO_PATH);

            while (c.moveToNext()) {
                Pet pet = new Pet();
                pet.setId(c.getLong(idxId));
                pet.setNome(c.getString(idxNome));
                pet.setEspecieRaca(c.getString(idxEspecie));
                pet.setCodigoChip(c.getString(idxChip));
                if (idxFoto != -1) {
                    pet.setFotoPath(c.getString(idxFoto));
                }
                lista.add(pet);
            }
        }
        return lista;
    }
}