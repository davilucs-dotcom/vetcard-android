package com.example.vetcard.ui;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.vetcard.MainActivity;
import com.example.vetcard.util.DateSemaforoUtils;

public class CarteiraDigitalActivity extends AppCompatActivity {

    public static final String EXTRA_FILTRO_STATUS = "extra_filtro_status";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        int filtro = getIntent().getIntExtra(EXTRA_FILTRO_STATUS, DateSemaforoUtils.STATUS_TODOS);
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(MainActivity.EXTRA_ABA_INICIAL, MainActivity.ABA_CARTEIRA);
        intent.putExtra(MainActivity.EXTRA_FILTRO_STATUS, filtro);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }
}