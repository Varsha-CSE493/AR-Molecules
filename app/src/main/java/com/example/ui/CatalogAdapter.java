package com.example.ui;

import android.graphics.drawable.GradientDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.R;
import com.example.ar.ArMoleculeRenderer.AppMode;
import com.example.model.ChemicalReaction;
import com.example.model.Element;
import com.example.model.Molecule;
import java.util.List;

/**
 * Horizontal RecyclerView adapter switching cleanly between the 10 Molecules and 4 Chemical Reactions.
 */
public final class CatalogAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private static final int TYPE_MOLECULE = 0;
    private static final int TYPE_REACTION = 1;

    public interface SelectionListener {
        void onMoleculeSelected(Molecule molecule, int position);
        void onReactionSelected(ChemicalReaction reaction, int position);
    }

    private final List<Molecule> molecules;
    private final List<ChemicalReaction> reactions;
    private final SelectionListener listener;

    private AppMode mode = AppMode.MOLECULES;
    private int selectedMoleculeIndex = 0;
    private int selectedReactionIndex = 0;

    public CatalogAdapter(
            List<Molecule> molecules,
            List<ChemicalReaction> reactions,
            SelectionListener listener) {
        this.molecules = molecules;
        this.reactions = reactions;
        this.listener = listener;
    }

    public void setMode(AppMode newMode) {
        this.mode = newMode;
        notifyDataSetChanged();
    }

    public void setSelectedMoleculeIndex(int index) {
        int prev = selectedMoleculeIndex;
        selectedMoleculeIndex = index;
        if (mode == AppMode.MOLECULES) {
            notifyItemChanged(prev);
            notifyItemChanged(index);
        }
    }

    public void setSelectedReactionIndex(int index) {
        int prev = selectedReactionIndex;
        selectedReactionIndex = index;
        if (mode == AppMode.REACTIONS) {
            notifyItemChanged(prev);
            notifyItemChanged(index);
        }
    }

    @Override
    public int getItemViewType(int position) {
        return mode == AppMode.MOLECULES ? TYPE_MOLECULE : TYPE_REACTION;
    }

    @Override
    public int getItemCount() {
        return mode == AppMode.MOLECULES ? molecules.size() : reactions.size();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_MOLECULE) {
            View v = inflater.inflate(R.layout.item_molecule_card, parent, false);
            return new MoleculeHolder(v);
        } else {
            View v = inflater.inflate(R.layout.item_reaction_card, parent, false);
            return new ReactionHolder(v);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        if (holder instanceof MoleculeHolder) {
            Molecule m = molecules.get(position);
            boolean selected = position == selectedMoleculeIndex;
            ((MoleculeHolder) holder).bind(m, selected, () -> {
                setSelectedMoleculeIndex(position);
                listener.onMoleculeSelected(m, position);
            });
        } else if (holder instanceof ReactionHolder) {
            ChemicalReaction r = reactions.get(position);
            boolean selected = position == selectedReactionIndex;
            ((ReactionHolder) holder).bind(r, selected, () -> {
                setSelectedReactionIndex(position);
                listener.onReactionSelected(r, position);
            });
        }
    }

    static final class MoleculeHolder extends RecyclerView.ViewHolder {
        private final LinearLayout cardRoot;
        private final TextView tvFormula;
        private final TextView tvName;
        private final TextView tvGeometry;
        private final LinearLayout dotsContainer;

        MoleculeHolder(@NonNull View itemView) {
            super(itemView);
            cardRoot = itemView.findViewById(R.id.card_root);
            tvFormula = itemView.findViewById(R.id.tv_formula);
            tvName = itemView.findViewById(R.id.tv_name);
            tvGeometry = itemView.findViewById(R.id.tv_geometry);
            dotsContainer = itemView.findViewById(R.id.element_dots_container);
        }

        void bind(Molecule molecule, boolean selected, Runnable onClick) {
            tvFormula.setText(molecule.formula);
            tvName.setText(molecule.name);
            tvGeometry.setText(molecule.geometryName + " \u2022 " + molecule.bondAngle);
            cardRoot.setBackgroundResource(
                    selected ? R.drawable.bg_molecule_card_selected : R.drawable.bg_molecule_card);

            dotsContainer.removeAllViews();
            float density = itemView.getResources().getDisplayMetrics().density;
            int dotSize = Math.round(9 * density);
            int margin = Math.round(3 * density);
            for (Element element : molecule.getUniqueElements()) {
                View dot = new View(itemView.getContext());
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dotSize, dotSize);
                lp.setMarginStart(margin);
                dot.setLayoutParams(lp);
                GradientDrawable bg = new GradientDrawable();
                bg.setShape(GradientDrawable.OVAL);
                bg.setColor(element.colorArgb);
                bg.setStroke(Math.round(1 * density), 0x8894A3B8);
                dot.setBackground(bg);
                dotsContainer.addView(dot);
            }

            cardRoot.setOnClickListener(v -> onClick.run());
        }
    }

    static final class ReactionHolder extends RecyclerView.ViewHolder {
        private final LinearLayout cardRoot;
        private final TextView tvEquation;
        private final TextView tvTitle;
        private final TextView tvEnergy;

        ReactionHolder(@NonNull View itemView) {
            super(itemView);
            cardRoot = itemView.findViewById(R.id.reaction_card_root);
            tvEquation = itemView.findViewById(R.id.tv_reaction_equation);
            tvTitle = itemView.findViewById(R.id.tv_reaction_title);
            tvEnergy = itemView.findViewById(R.id.tv_reaction_energy);
        }

        void bind(ChemicalReaction reaction, boolean selected, Runnable onClick) {
            tvEquation.setText(reaction.equation);
            tvTitle.setText(reaction.title);
            tvEnergy.setText(reaction.energyTag);
            cardRoot.setBackgroundResource(
                    selected ? R.drawable.bg_molecule_card_selected : R.drawable.bg_molecule_card);
            cardRoot.setOnClickListener(v -> onClick.run());
        }
    }
}
