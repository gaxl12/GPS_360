package mx.edu.uth.gps360.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import mx.edu.uth.gps360.R;
import mx.edu.uth.gps360.dto.Trayecto;

public class TrayectoAdapter extends RecyclerView.Adapter<TrayectoAdapter.ViewHolder> {

    private List<Trayecto> listaTrayectos;

    public TrayectoAdapter(List<Trayecto> listaTrayectos) {
        this.listaTrayectos = listaTrayectos;
    }

    public void actualizarLista(List<Trayecto> nuevaLista) {
        this.listaTrayectos = nuevaLista;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_trayecto, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Trayecto item = listaTrayectos.get(position);

        holder.tvNombre.setText(item.getNombre());
        holder.tvFecha.setText(formatearFecha(item.getFechaCreacion()));
        holder.tvPuntos.setText(item.getPuntos() + " puntos GPS");
    }

    @Override
    public int getItemCount() {
        return listaTrayectos != null ? listaTrayectos.size() : 0;
    }

    private String formatearFecha(String fechaOriginal) {
        if (fechaOriginal == null || fechaOriginal.isEmpty()) return "Sin fecha";
        try {
            SimpleDateFormat entrada = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
            SimpleDateFormat salida = new SimpleDateFormat("dd MMM yyyy • hh:mm a", new Locale("es", "MX"));
            Date date = entrada.parse(fechaOriginal);
            return date != null ? salida.format(date) : fechaOriginal;
        } catch (Exception e) {
            return fechaOriginal;
        }
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvNombre, tvFecha, tvPuntos;
        ImageButton btnOpciones;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvNombre = itemView.findViewById(R.id.tvNombreTrayecto);
            tvFecha = itemView.findViewById(R.id.tvFechaTrayecto);
            tvPuntos = itemView.findViewById(R.id.tvPuntosTrayecto);
            btnOpciones = itemView.findViewById(R.id.btnOpcionesTrayecto);
        }
    }
}