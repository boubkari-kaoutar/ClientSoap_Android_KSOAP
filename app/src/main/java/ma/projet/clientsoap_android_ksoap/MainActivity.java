package ma.projet.clientsoap_android_ksoap;


import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ma.projet.clientsoap_android_ksoap.adapter.CompteAdapter;
import ma.projet.clientsoap_android_ksoap.beans.Compte;
import ma.projet.clientsoap_android_ksoap.beans.TypeCompte;
import ma.projet.clientsoap_android_ksoap.ws.Service;

public class MainActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private Button btnAdd;
    private CompteAdapter adapter;
    private Service service;
    private ExecutorService executorService;
    private Handler mainHandler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        executorService = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());
        service = new Service();
        adapter = new CompteAdapter();

        initViews();
        setupRecyclerView();
        setupListeners();
        loadComptes();
    }

    /**
     * Initialise les vues.
     */
    private void initViews() {
        recyclerView = findViewById(R.id.recyclerView);
        btnAdd = findViewById(R.id.fabAdd);
    }

    /**
     * Configure le RecyclerView.
     */
    private void setupRecyclerView() {
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        adapter.setOnDeleteClickListener(new CompteAdapter.OnDeleteClickListener() {
            @Override
            public void onDeleteClick(final Compte compte) {
                new MaterialAlertDialogBuilder(MainActivity.this)
                        .setTitle("Supprimer le compte")
                        .setMessage("Voulez-vous vraiment supprimer ce compte ?")
                        .setPositiveButton("Supprimer", (dialog, which) -> {
                            executorService.execute(() -> {
                                final boolean success = service.deleteCompte(compte.getId());
                                mainHandler.post(() -> {
                                    if (success) {
                                        adapter.removeCompte(compte);
                                        Toast.makeText(MainActivity.this,
                                                "Compte supprimé.", Toast.LENGTH_SHORT).show();
                                    } else {
                                        Toast.makeText(MainActivity.this,
                                                "Erreur lors de la suppression.",
                                                Toast.LENGTH_SHORT).show();
                                    }
                                });
                            });
                        })
                        .setNegativeButton("Annuler", null)
                        .show();
            }
        });

        adapter.setOnEditClickListener(new CompteAdapter.OnEditClickListener() {
            @Override
            public void onEditClick(Compte compte) {
                Toast.makeText(MainActivity.this,
                        "Modification du compte " + compte.getId(),
                        Toast.LENGTH_SHORT).show();
                // Implémentez ici la logique de modification
            }
        });
    }

    /**
     * Configure les listeners.
     */
    private void setupListeners() {
        btnAdd.setOnClickListener(v -> showAddCompteDialog());
    }

    /**
     * Affiche la boîte de dialogue pour ajouter un compte.
     */
    private void showAddCompteDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.popup, null);

        final TextInputEditText etSolde = dialogView.findViewById(R.id.etSolde);
        final RadioButton radioCourant = dialogView.findViewById(R.id.radioCourant);

        new MaterialAlertDialogBuilder(this)
                .setView(dialogView)
                .setTitle("Nouveau compte")
                .setPositiveButton("Ajouter", (dialog, which) -> {
                    String soldeText = etSolde.getText() != null ?
                            etSolde.getText().toString() : "0";
                    final double solde = soldeText.isEmpty() ? 0.0 :
                            Double.parseDouble(soldeText);
                    final TypeCompte type = radioCourant.isChecked() ?
                            TypeCompte.COURANT : TypeCompte.EPARGNE;

                    executorService.execute(() -> {
                        final boolean success = service.createCompte(solde, type);
                        mainHandler.post(() -> {
                            if (success) {
                                Toast.makeText(MainActivity.this,
                                        "Compte ajouté.", Toast.LENGTH_SHORT).show();
                                loadComptes();
                            } else {
                                Toast.makeText(MainActivity.this,
                                        "Erreur lors de l'ajout.",
                                        Toast.LENGTH_SHORT).show();
                            }
                        });
                    });
                })
                .setNegativeButton("Annuler", null)
                .show();
    }

    /**
     * Charge la liste des comptes depuis le service SOAP.
     */
    private void loadComptes() {
        executorService.execute(() -> {
            // Déplacer la gestion de l'exception au niveau du thread de l'Executor
            List<Compte> comptes = Collections.emptyList();
            String errorMessage = null;

            try {
                comptes = service.getComptes();
            } catch (Exception e) {
                // Capturer toute exception réseau/SOAP
                e.printStackTrace();
                errorMessage = "Erreur de connexion/parsing: " + e.getMessage();
            }

            final List<Compte> finalComptes = comptes;
            final String finalErrorMessage = errorMessage;

            mainHandler.post(() -> {
                if (finalErrorMessage != null) {
                    Toast.makeText(MainActivity.this, finalErrorMessage, Toast.LENGTH_LONG).show();
                } else if (!finalComptes.isEmpty()) {
                    adapter.updateComptes(finalComptes);
                } else {
                    // Si comptes est vide et pas d'erreur, c'est que le service a retourné une liste vide
                    Toast.makeText(MainActivity.this,
                            "Aucun compte trouvé ou erreur lors du chargement.", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
    }
}