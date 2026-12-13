package putraa.jo.mediastoregson.ui

import android.os.Bundle
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.snackbar.Snackbar
import putraa.jo.mediastoregson.R
import putraa.jo.mediastoregson.data.User
import putraa.jo.mediastoregson.data.UserRepository
import putraa.jo.mediastoregson.databinding.ActivityMainBinding
import putraa.jo.mediastoregson.viewmodel.UserViewModel
import putraa.jo.mediastoregson.viewmodel.UserViewModelFactory

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private lateinit var viewModel: UserViewModel
    private lateinit var userAdapter: UserAdapter

    private val exportLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            uri?.let {
                viewModel.exportToUri(it)
                Snackbar.make(binding.root, "Data berhasil diexport", Snackbar.LENGTH_SHORT).show()
            }
        }

    private val importLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            uri?.let {
                viewModel.mergeImport(it)
                Snackbar.make(binding.root, "Data berhasil diimport", Snackbar.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val repository = UserRepository(applicationContext)
        viewModel = ViewModelProvider(
            this,
            UserViewModelFactory(repository)
        )[UserViewModel::class.java]

        userAdapter = UserAdapter(
            onEdit = ::editUser,
            onDelete = ::deleteUser
        )
        binding.recyclerView.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = userAdapter
        }

        viewModel.users.observe(this) { users ->
            userAdapter.submitList(users)
        }
        viewModel.loadUsers()

        binding.btnAdd.setOnClickListener { saveUser() }
        binding.btnExport.setOnClickListener { exportLauncher.launch("users.json") }
        binding.btnImport.setOnClickListener {
            importLauncher.launch(arrayOf("application/json"))
        }
    }

    private fun saveUser() {
        val name = binding.etName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        if (name.isEmpty()) {
            binding.etName.error = getString(R.string.nama)
            binding.etName.requestFocus()
            return
        }
        if (email.isEmpty()) {
            binding.etEmail.error = getString(R.string.email)
            binding.etEmail.requestFocus()
            return
        }

        val id = binding.etId.text.toString()
        val user = if (id.isBlank()) {
            User(name = name, email = email)
        } else {
            User(id = id, name = name, email = email)
        }
        viewModel.addOrUpdate(user)
        clearForm()
    }

    private fun editUser(user: User) {
        binding.etId.setText(user.id)
        binding.etName.setText(user.name)
        binding.etEmail.setText(user.email)
        binding.btnAdd.setText(R.string.update)
        binding.etName.requestFocus()
    }

    private fun deleteUser(user: User) {
        AlertDialog.Builder(this)
            .setTitle("Hapus Data")
            .setMessage("Yakin ingin menghapus user dengan id:\n${user.id}?")
            .setPositiveButton("Ya") { _, _ ->
                viewModel.deleteUser(user)
                Snackbar.make(binding.root, "Data berhasil dihapus", Snackbar.LENGTH_LONG)
                    .setAction("UNDO") {
                        viewModel.undoDelete()
                    }
                    .show()
            }
            .setNegativeButton("Batal", null)
            .show()
    }

    private fun clearForm() {
        binding.etId.text.clear()
        binding.etName.text.clear()
        binding.etEmail.text.clear()
        binding.btnAdd.setText(R.string.add)
    }
}
