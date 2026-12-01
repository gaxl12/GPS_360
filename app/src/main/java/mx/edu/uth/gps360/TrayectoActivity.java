package mx.edu.uth.gps360;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.Chronometer;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.Priority;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationServices;

import java.util.Locale;

import mx.edu.uth.gps360.dto.CoordenadaResponse;
import mx.edu.uth.gps360.ws.ApiClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TrayectoActivity extends AppCompatActivity {

    private static final long INTERVALO_MS = 1000;
    private static final float PRECISION_MAX_M = 30f;
    private static final float DISTANCIA_MIN_M = 3f;
    private EditText etTrayecto;
    private Button btnCaptura;
    private Button btnPausa;
    private Chronometer cronometro;
    private TextView tvEstado;
    private TextView tvUltimaCoordenada;
    private TextView tvDistancia;
    private TextView tvPuntos;
    private FusedLocationProviderClient clienteUbicacion;
    private LocationRequest locationRequest;
    private LocationCallback locationCallBack;
    private boolean capturando = false;
    private boolean pausado = false;
    private long tiempoPausadoMs = 0;
    private float distanciaMetros =0f;
    private Location ultimaUbicacion = null;
    private int puntosEnviados=0;
    private  int puntosCapturados=0;
    private String usuario;
    private String trayecto;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_trayecto);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        etTrayecto = findViewById(R.id.etTrayecto);
        btnCaptura = findViewById(R.id.btnCaptura);
        tvEstado = findViewById(R.id.tvEstado);
        tvUltimaCoordenada = findViewById(R.id.tvUltimaCoordenada);
        cronometro = findViewById(R.id.cronometro);
        btnPausa = findViewById(R.id.btnPausa);
        tvDistancia = findViewById(R.id.tvDistancia);
        tvPuntos = findViewById(R.id.tvPuntos);

        usuario = getIntent().getStringExtra("usuario");
        if(usuario == null){
            usuario = "invitado";
        }

        clienteUbicacion = LocationServices.getFusedLocationProviderClient(this);

        locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY,INTERVALO_MS).setMinUpdateIntervalMillis(INTERVALO_MS/2).build();

        locationCallBack = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                Location ubicacion = locationResult.getLastLocation();
                if (ubicacion == null) {
                    return;
                }

                // Descarta lecturas con mala precisión
                if (ubicacion.hasAccuracy() && ubicacion.getAccuracy() > PRECISION_MAX_M) {
                    tvEstado.setText("Esperando mejor señal GPS...");
                    return;
                }

                // Distancia recorrida
                if (ultimaUbicacion == null) {
                    ultimaUbicacion = ubicacion;
                } else {
                    float d = ultimaUbicacion.distanceTo(ubicacion);
                    if (d >= DISTANCIA_MIN_M) {
                        distanciaMetros += d;
                        ultimaUbicacion = ubicacion;
                    }
                }

                puntosCapturados++;
                actualizarContadores();
                enviarCoordenada(ubicacion.getLatitude(), ubicacion.getLongitude());
            }
        };

        btnCaptura.setOnClickListener(v ->{
            if(capturando){
                detenerCaptura();
            }else{
                validarYComenzar();
            }
        });

        btnPausa.setOnClickListener(v ->{
            if(!capturando){
                return;
            }
            if(pausado){
                reanudarCaptura();
            }else{
                pausarCaptura();
            }
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true){
            @Override
            public void handleOnBackPressed() {
                if(capturando){
                    Toast.makeText(TrayectoActivity.this, "Deten la captura antes de salir", Toast.LENGTH_SHORT).show();
                }else{
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }
    private final ActivityResultLauncher<String[]> permisosLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(),
                    resultado ->{
                        Boolean finaccess = resultado.get(
                                Manifest.permission.ACCESS_FINE_LOCATION);
                        if (Boolean.TRUE.equals(finaccess)){
                            iniciarCaptura();
                        }else {
                            Toast.makeText(this,
                                    "Se necesita permiso de ubicacion", Toast.LENGTH_SHORT).show();
                        }
                    });

    private void validarYComenzar(){
        trayecto=etTrayecto.getText().toString().trim();
        if(trayecto.isEmpty()){
            etTrayecto.setError("Escribe el nombre del trayecto");
            return;
        }

        if(ContextCompat.checkSelfPermission(this,Manifest.permission.ACCESS_FINE_LOCATION)== PackageManager.PERMISSION_GRANTED){
            iniciarCaptura();
        }else{
            permisosLauncher.launch(new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
            });
        }
    }

    @SuppressLint("MissingPermission")
    private void iniciarCaptura(){
        clienteUbicacion.requestLocationUpdates(locationRequest, locationCallBack,
                getMainLooper());
        capturando=true;
        pausado=false;
        puntosCapturados=0;
        puntosEnviados=0;
        distanciaMetros=0f;
        ultimaUbicacion=null;
        tiempoPausadoMs=0;

        cronometro.setBase(SystemClock.elapsedRealtime());
        cronometro.start();

        etTrayecto.setEnabled(false);
        btnCaptura.setText("Detener captura");
        btnPausa.setEnabled(true);
        btnPausa.setText("Pausar");
        tvEstado.setText("Capturando... esperando la primera coordenada");
        actualizarContadores();

        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void pausarCaptura(){
        clienteUbicacion.removeLocationUpdates(locationCallBack);
        pausado=true;

        tiempoPausadoMs= SystemClock.elapsedRealtime()-cronometro.getBase();
        cronometro.stop();

        btnPausa.setText("Reanudar");
        tvEstado.setText("Captura en pausa");
    }

    @SuppressLint("MissingPermission")
    private void reanudarCaptura(){
        clienteUbicacion.requestLocationUpdates(locationRequest, locationCallBack,getMainLooper());
        pausado=false;

        ultimaUbicacion = null;

        cronometro.setBase(SystemClock.elapsedRealtime()-tiempoPausadoMs);
        cronometro.start();

        btnPausa.setText("Pausar");
        tvEstado.setText("Capturando...");

    }

    private void detenerCaptura(){
        clienteUbicacion.removeLocationUpdates(locationCallBack);
        cronometro.stop();

        capturando=false;
        pausado=false;
        etTrayecto.setEnabled(true);
        btnCaptura.setText("Iniciar Captura");
        btnPausa.setText("Pausar");
        tvEstado.setText("Captura detenida. Puntos enviados: "+puntosEnviados+ " de "+puntosCapturados);

        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    }

    private void actualizarContadores() {
        tvDistancia.setText("Distancia: " + formatearDistancia(distanciaMetros));
        tvPuntos.setText("Puntos: " + puntosCapturados);
    }

    private String formatearDistancia(float metros) {
        if (metros < 1000f) {
            return String.format(Locale.US, "%.0f m", metros);
        }
        return String.format(Locale.US, "%.2f km", metros / 1000f);
    }

    private void enviarCoordenada(double latitud, double longitud) {
        tvUltimaCoordenada.setText(String.format(Locale.US, "Ultima: %.7f, %.7f", latitud, longitud));

        ApiClient.getService()
                .guardarCoordenada(usuario, trayecto, latitud, longitud)
                .enqueue(new Callback<CoordenadaResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<CoordenadaResponse> call,
                                           @NonNull Response<CoordenadaResponse> response) {
                        CoordenadaResponse body = response.body();
                        if (response.isSuccessful() && body != null && body.isGuardado()) {
                            puntosEnviados++;
                            if (capturando && !pausado) {
                                tvEstado.setText("Capturando... puntos enviados: " + puntosEnviados);
                            }
                        } else if (capturando && !pausado) {
                            tvEstado.setText("El servidor respondio con error (" + response.code() + ")");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<CoordenadaResponse> call, @NonNull Throwable t) {
                        if (capturando && !pausado) {
                            tvEstado.setText("Sin conexion: este punto no se envio");
                        }
                    }
                });
    }

    @Override
    protected void onDestroy(){
        super.onDestroy();
        if (capturando){
            clienteUbicacion.removeLocationUpdates(locationCallBack);
        }

    }
}