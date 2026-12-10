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
        return buscarOuCriar(nome, especieRaca, codigoChip, null, null);
    }

    public long buscarOuCriar(String nome, String especieRaca, String codigoChip, String fotoPath) {
        return buscarOuCriar(nome, especieRaca, codigoChip, fotoPath, null);
    }

    public long buscarOuCriar(String nome, String especieRaca, String codigoChip, String fotoPath, Double pesoKg) {
        String nomeLimpo = nome.trim();
        String especieLimpa = especieRaca.trim();
        String chipLimpo = normalizarOpcional(codigoChip);
        String fotoLimpa = normalizarOpcional(fotoPath);

        SQLiteDatabase db = dbHelper.getWritableDatabase();

        String sql = "SELECT " + PetEntry.COL_ID + " FROM " + PetEntry.TABLE_NAME +
                " WHERE LOWER(" + PetEntry.COL_NOME + ") = LOWER(?) AND LOWER(" +
                PetEntry.COL_ESPECIE_RACA + ") = LOWER(?) LIMIT 1";

        try (Cursor c = db.rawQuery(sql, new String[]{nomeLimpo, especieLimpa})) {
            if (c.moveToFirst()) {
                long petId = c.getLong(c.getColumnIndexOrThrow(PetEntry.COL_ID));
                atualizarDadosPet(db, petId, nomeLimpo, especieLimpa, chipLimpo, fotoLimpa, pesoKg, false);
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
        if (pesoKg != null && pesoKg > 0) {
            cv.put(PetEntry.COL_PESO_KG, pesoKg);
        } else {
            cv.putNull(PetEntry.COL_PESO_KG);
        }
        return db.insertOrThrow(PetEntry.TABLE_NAME, null, cv);
    }

    public void atualizarPet(long petId, String nome, String especieRaca, String codigoChip, String fotoPath) {
        atualizarPet(petId, nome, especieRaca, codigoChip, fotoPath, null);
    }

    public void atualizarPet(long petId, String nome, String especieRaca, String codigoChip,
                             String fotoPath, Double pesoKg) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        atualizarDadosPet(
                db,
                petId,
                nome.trim(),
                especieRaca.trim(),
                normalizarOpcional(codigoChip),
                normalizarOpcional(fotoPath),
                pesoKg,
                true
        );
    }

    public int excluirPorId(long petId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        return db.delete(
                PetEntry.TABLE_NAME,
                PetEntry.COL_ID + " = ?",
                new String[]{String.valueOf(petId)}
        );
    }

    public int contarReferenciasFoto(String fotoPath) {
        String fotoLimpa = normalizarOpcional(fotoPath);
        if (fotoLimpa == null) {
            return 0;
        }
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM " + PetEntry.TABLE_NAME +
                " WHERE " + PetEntry.COL_FOTO_PATH + " = ?";
        try (Cursor c = db.rawQuery(sql, new String[]{fotoLimpa})) {
            if (c.moveToFirst()) {
                return c.getInt(0);
            }
        }
        return 0;
    }

    private void atualizarDadosPet(SQLiteDatabase db, long petId, String nome, String especieRaca,
                                   String chip, String fotoPath, Double pesoKg,
                                   boolean permitirLimparOpcionais) {
        ContentValues cv = new ContentValues();
        cv.put(PetEntry.COL_NOME, nome);
        cv.put(PetEntry.COL_ESPECIE_RACA, especieRaca);
        if (chip != null) {
            cv.put(PetEntry.COL_CODIGO_CHIP, chip);
        } else if (permitirLimparOpcionais) {
            cv.putNull(PetEntry.COL_CODIGO_CHIP);
        }
        if (fotoPath != null) {
            cv.put(PetEntry.COL_FOTO_PATH, fotoPath);
        } else if (permitirLimparOpcionais) {
            cv.putNull(PetEntry.COL_FOTO_PATH);
        }
        if (pesoKg != null && pesoKg > 0) {
            cv.put(PetEntry.COL_PESO_KG, pesoKg);
        } else if (permitirLimparOpcionais) {
            cv.putNull(PetEntry.COL_PESO_KG);
        }
        db.update(PetEntry.TABLE_NAME, cv, PetEntry.COL_ID + " = ?",
                new String[]{String.valueOf(petId)});
    }

    private String normalizarOpcional(String valor) {
        if (valor == null) {
            return null;
        }
        String limpo = valor.trim();
        return limpo.isEmpty() ? null : limpo;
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
            int idxPeso = c.getColumnIndex(PetEntry.COL_PESO_KG);

            while (c.moveToNext()) {
                Pet pet = new Pet();
                pet.setId(c.getLong(idxId));
                pet.setNome(c.getString(idxNome));
                pet.setEspecieRaca(c.getString(idxEspecie));
                pet.setCodigoChip(c.getString(idxChip));
                if (idxFoto != -1) {
                    pet.setFotoPath(c.getString(idxFoto));
                }
                if (idxPeso != -1 && !c.isNull(idxPeso)) {
                    pet.setPesoKg(c.getDouble(idxPeso));
                }
                lista.add(pet);
            }
        }
        return lista;
    }
}