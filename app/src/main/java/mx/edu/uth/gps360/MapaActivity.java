package mx.edu.uth.gps360;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import mx.edu.uth.gps360.dto.Coordenada;
import mx.edu.uth.gps360.dto.DetalleTrayectoResponse;
import mx.edu.uth.gps360.ws.ApiClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class MapaActivity extends AppCompatActivity {

    private static class PuntoValido {
        final GeoPoint geoPoint;
        final String fechaOriginal;
        final Date fechaParsed;

        PuntoValido(GeoPoint geoPoint, String fechaOriginal, Date fechaParsed) {
            this.geoPoint = geoPoint;
            this.fechaOriginal = fechaOriginal;
            this.fechaParsed = fechaParsed;
        }
    }

    private MapView mapView;
    private Button btnCentrarRuta;
    private TextView tvTituloMapa;
    private TextView tvSubtituloMapa;
    private TextView tvDistancia;
    private TextView tvDuracion;
    private TextView tvPuntosMapa;
    private TextView tvEstadoMapa;
    private ProgressBar progressBarMapa;

    private String usuario;
    private String trayecto;
    private final List<GeoPoint> puntosGeo = new ArrayList<>();
    private BoundingBox boundingBoxRuta;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mapa);

        Configuration.getInstance().setUserAgentValue(getPackageName());

        mapView = findViewById(R.id.mapView);
        btnCentrarRuta = findViewById(R.id.btnCentrarRuta);
        tvTituloMapa = findViewById(R.id.tvTituloMapa);
        tvSubtituloMapa = findViewById(R.id.tvSubtituloMapa);
        tvDistancia = findViewById(R.id.tvDistancia);
        tvDuracion = findViewById(R.id.tvDuracion);
        tvPuntosMapa = findViewById(R.id.tvPuntosMapa);
        tvEstadoMapa = findViewById(R.id.tvEstadoMapa);
        progressBarMapa = findViewById(R.id.progressBarMapa);

        // Configuración inicial del mapa
        mapView.setTileSource(TileSourceFactory.MAPNIK);
        mapView.setMultiTouchControls(true);

        // Centro provisional mientras cargan los datos
        GeoPoint centroInicial = new GeoPoint(19.0414, -98.2063);
        mapView.getController().setZoom(15.0);
        mapView.getController().setCenter(centroInicial);

        // Obtener extras del Intent
        if (getIntent().hasExtra("usuario")) {
            usuario = getIntent().getStringExtra("usuario");
        }
        if (getIntent().hasExtra("trayecto")) {
            trayecto = getIntent().getStringExtra("trayecto");
        }

        if (usuario == null || usuario.trim().isEmpty()) {
            mostrarErrorEstado("No se recibió el usuario para consultar el trayecto.");
            btnCentrarRuta.setEnabled(false);
            return;
        }

        if (trayecto != null && !trayecto.trim().isEmpty()) {
            tvTituloMapa.setText("Trayecto: " + trayecto);
            tvSubtituloMapa.setText("Usuario: " + usuario);
            tvSubtituloMapa.setVisibility(View.VISIBLE);
        } else {
            tvTituloMapa.setText("Mapa del recorrido");
        }

        btnCentrarRuta.setOnClickListener(v -> centrarRecorrido());

        cargarCoordenadasTrayecto();
    }

    private void cargarCoordenadasTrayecto() {
        if (trayecto == null || trayecto.trim().isEmpty()) {
            mostrarErrorEstado("No se especificó un trayecto para consultar.");
            return;
        }

        progressBarMapa.setVisibility(View.VISIBLE);
        tvEstadoMapa.setVisibility(View.GONE);

        ApiClient.getService().getCoordenadas(usuario, trayecto)
                .enqueue(new Callback<DetalleTrayectoResponse>() {
                    @Override
                    public void onResponse(@NonNull Call<DetalleTrayectoResponse> call,
                                           @NonNull Response<DetalleTrayectoResponse> response) {
                        progressBarMapa.setVisibility(View.GONE);
                        if (response.isSuccessful() && response.body() != null) {
                            DetalleTrayectoResponse body = response.body();
                            if (body.isEncontrado() && body.getCoordenadas() != null && !body.getCoordenadas().isEmpty()) {
                                procesarCoordenadas(body.getCoordenadas());
                            } else {
                                String msg = body.getMensaje() != null ? body.getMensaje() : "No se encontraron puntos GPS para este trayecto.";
                                mostrarErrorEstado(msg);
                            }
                        } else {
                            mostrarErrorEstado("Error en la respuesta del servidor (" + response.code() + ").");
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<DetalleTrayectoResponse> call, @NonNull Throwable t) {
                        progressBarMapa.setVisibility(View.GONE);
                        mostrarErrorEstado("Error de conexión: " + t.getMessage());
                    }
                });
    }

    private void procesarCoordenadas(List<Coordenada> listaCoordenadas) {
        puntosGeo.clear();
        mapView.getOverlays().clear();

        List<PuntoValido> puntosValidos = new ArrayList<>();

        for (Coordenada c : listaCoordenadas) {
            if (c != null && c.getLatitud() != null && c.getLongitud() != null) {
                try {
                    double lat = Double.parseDouble(c.getLatitud().trim());
                    double lon = Double.parseDouble(c.getLongitud().trim());

                    // Validar latitud (-90 a 90), longitud (-180 a 180) y que sean números finitos
                    if (Double.isFinite(lat) && Double.isFinite(lon) &&
                            lat >= -90.0 && lat <= 90.0 &&
                            lon >= -180.0 && lon <= 180.0) {

                        Date dateParsed = parseFecha(c.getFechaReguistro());
                        GeoPoint point = new GeoPoint(lat, lon);
                        puntosValidos.add(new PuntoValido(point, c.getFechaReguistro(), dateParsed));
                    }
                } catch (NumberFormatException e) {
                    // Ignorar coordenada con formato numérico inválido
                }
            }
        }

        if (puntosValidos.isEmpty()) {
            mostrarErrorEstado("No existen coordenadas válidas en este trayecto.");
            return;
        }

        // Verificar si todas las fechas son válidas para ordenar cronológicamente
        boolean todasTienenFecha = true;
        for (PuntoValido pv : puntosValidos) {
            if (pv.fechaParsed == null) {
                todasTienenFecha = false;
                break;
            }
        }

        if (todasTienenFecha) {
            Collections.sort(puntosValidos, (p1, p2) -> p1.fechaParsed.compareTo(p2.fechaParsed));
        }

        // Construir la lista de GeoPoint ordenada/validada para osmdroid
        for (PuntoValido pv : puntosValidos) {
            puntosGeo.add(pv.geoPoint);
        }

        tvEstadoMapa.setVisibility(View.GONE);

        // 1. DIBUJAR POLILÍNEA CON COLOR Y GROSOR PERSONALIZADO
        Polyline polyline = new Polyline(mapView);
        polyline.setPoints(puntosGeo);
        polyline.getOutlinePaint().setColor(Color.parseColor("#1976D2")); // Azul personalizado
        polyline.getOutlinePaint().setStrokeWidth(8.0f);  // Grosor visible
        polyline.setTitle("Recorrido: " + trayecto);
        mapView.getOverlays().add(polyline);

        // 2. MARCADOR INICIAL
        PuntoValido inicioValido = puntosValidos.get(0);
        Marker markerInicio = new Marker(mapView);
        markerInicio.setPosition(inicioValido.geoPoint);
        markerInicio.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        markerInicio.setTitle("Inicio del trayecto");
        if (inicioValido.fechaOriginal != null && !inicioValido.fechaOriginal.trim().isEmpty()) {
            markerInicio.setSnippet("Fecha: " + inicioValido.fechaOriginal);
        }
        markerInicio.setIcon(ContextCompat.getDrawable(this, R.drawable.ic_marker_start));
        mapView.getOverlays().add(markerInicio);

        // 3. MARCADOR FINAL (si hay más de 1 punto válido)
        if (puntosValidos.size() > 1) {
            PuntoValido finValido = puntosValidos.get(puntosValidos.size() - 1);
            Marker markerFin = new Marker(mapView);
            markerFin.setPosition(finValido.geoPoint);
            markerFin.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            markerFin.setTitle("Fin del trayecto");
            if (finValido.fechaOriginal != null && !finValido.fechaOriginal.trim().isEmpty()) {
                markerFin.setSnippet("Fecha: " + finValido.fechaOriginal);
            }
            markerFin.setIcon(ContextCompat.getDrawable(this, R.drawable.ic_marker_end));
            mapView.getOverlays().add(markerFin);
        }

        // 4. CALCULAR DISTANCIA TOTAL
        if (puntosValidos.size() < 2) {
            tvDistancia.setText("0 m");
        } else {
            double distanciaMetros = calcularDistanciaTotal(puntosGeo);
            tvDistancia.setText(formatearDistancia(distanciaMetros));
        }

        // 5. CALCULAR DURACIÓN DEL TRAYECTO
        String duracionStr = calcularDuracion(puntosValidos);
        tvDuracion.setText(duracionStr);

        // 6. ACTUALIZAR CANTIDAD DE PUNTOS VÁLIDOS
        tvPuntosMapa.setText(puntosGeo.size() + " puntos");

        // 7. ENCUADRE DE LA RUTA Y CENTRADO AUTOMÁTICO
        boundingBoxRuta = BoundingBox.fromGeoPoints(puntosGeo);
        centrarRecorrido();

        mapView.invalidate();
    }

    private double calcularDistanciaTotal(List<GeoPoint> puntos) {
        if (puntos.size() < 2) {
            return 0.0;
        }
        double distanciaTotal = 0.0;
        for (int i = 0; i < puntos.size() - 1; i++) {
            distanciaTotal += puntos.get(i).distanceToAsDouble(puntos.get(i + 1));
        }
        return distanciaTotal;
    }

    private String formatearDistancia(double metros) {
        if (metros >= 1000.0) {
            double km = metros / 1000.0;
            return String.format(Locale.getDefault(), "%.2f km", km);
        } else {
            return String.format(Locale.getDefault(), "%.0f m", metros);
        }
    }

    private String calcularDuracion(List<PuntoValido> puntosValidos) {
        if (puntosValidos == null || puntosValidos.size() < 2) {
            return "No disponible";
        }

        PuntoValido primero = puntosValidos.get(0);
        PuntoValido ultimo = puntosValidos.get(puntosValidos.size() - 1);

        if (primero.fechaParsed == null || ultimo.fechaParsed == null) {
            return "No disponible";
        }

        long difMs = ultimo.fechaParsed.getTime() - primero.fechaParsed.getTime();
        if (difMs < 0) {
            return "No disponible";
        }

        long segTotales = difMs / 1000;
        long horas = segTotales / 3600;
        long minutos = (segTotales % 3600) / 60;
        long segundos = segTotales % 60;

        if (horas > 0) {
            return String.format(Locale.getDefault(), "%dh %02dm %02ds", horas, minutos, segundos);
        } else if (minutos > 0) {
            return String.format(Locale.getDefault(), "%dm %02ds", minutos, segundos);
        } else {
            return String.format(Locale.getDefault(), "%ds", segundos);
        }
    }

    private Date parseFecha(String fechaStr) {
        if (fechaStr == null || fechaStr.trim().isEmpty()) {
            return null;
        }
        String[] formatos = new String[]{
                "yyyy-MM-dd HH:mm:ss",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy/MM/dd HH:mm:ss"
        };
        for (String fmt : formatos) {
            try {
                SimpleDateFormat sdf = new SimpleDateFormat(fmt, Locale.getDefault());
                sdf.setLenient(false); // Validación estricta de fechas
                return sdf.parse(fechaStr.trim());
            } catch (ParseException e) {
                // Probar el siguiente formato
            }
        }
        return null;
    }

    private void centrarRecorrido() {
        if (puntosGeo.isEmpty()) {
            Toast.makeText(this, "No hay recorrido disponible para centrar", Toast.LENGTH_SHORT).show();
            return;
        }

        if (puntosGeo.size() == 1) {
            mapView.getController().animateTo(puntosGeo.get(0));
            mapView.getController().setZoom(17.0);
        } else if (boundingBoxRuta != null) {
            mapView.post(() -> mapView.zoomToBoundingBox(boundingBoxRuta, true, 120));
        }
    }

    private void mostrarErrorEstado(String mensaje) {
        puntosGeo.clear();
        mapView.getOverlays().clear();
        boundingBoxRuta = null;
        tvDistancia.setText("--");
        tvDuracion.setText("--");
        if (tvPuntosMapa != null) {
            tvPuntosMapa.setText("0 puntos");
        }
        mapView.invalidate();

        tvEstadoMapa.setText(mensaje);
        tvEstadoMapa.setVisibility(View.VISIBLE);
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapView != null) {
            mapView.onResume();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapView != null) {
            mapView.onPause();
        }
    }
}
