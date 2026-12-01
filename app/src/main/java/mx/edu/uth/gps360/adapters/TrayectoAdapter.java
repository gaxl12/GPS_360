package mx.edu.uth.gps360.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.PopupMenu;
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

    public interface OnTrayectoActionListener {
        void onSeleccionar(Trayecto trayecto);
        void onRenombrar(Trayecto trayecto);
        void onEliminar(Trayecto trayecto);
    }

    private List<Trayecto> listaTrayectos;
    private OnTrayectoActionListener listener;

    public TrayectoAdapter(List<Trayecto> listaTrayectos, OnTrayectoActionListener listener) {
        this.listaTrayectos = listaTrayectos;
        this.listener = listener;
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

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onSeleccionar(item);
            }
        });

        holder.btnOpciones.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(v.getContext(), holder.btnOpciones);
            popup.getMenu().add(0, 1, 0, "Renombrar trayecto");
            popup.getMenu().add(0, 2, 1, "Eliminar trayecto");

            popup.setOnMenuItemClickListener(menuItem -> {
                if (listener != null) {
                    if (menuItem.getItemId() == 1) {
                        listener.onRenombrar(item);
                    } else if (menuItem.getItemId() == 2) {
                        listener.onEliminar(item);
                    }
                }
                return true;
            });
            popup.show();
        });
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