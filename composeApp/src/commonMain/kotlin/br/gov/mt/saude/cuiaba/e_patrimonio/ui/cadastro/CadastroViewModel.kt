package br.gov.mt.saude.cuiaba.e_patrimonio.ui.cadastro

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Grupo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Marca
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Material
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Modelo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.SubGrupo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.repository.PatrimonioRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class CadastroViewModel(
    private val repository: PatrimonioRepository
) : ViewModel() {

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    // Pesquisas independentes
    private val _grupoQuery = MutableStateFlow("")
    val grupoQuery: StateFlow<String> = _grupoQuery.asStateFlow()

    private val _subGrupoQuery = MutableStateFlow("")
    val subGrupoQuery: StateFlow<String> = _subGrupoQuery.asStateFlow()

    private val _materialQuery = MutableStateFlow("")
    val materialQuery: StateFlow<String> = _materialQuery.asStateFlow()

    private val _marcaQuery = MutableStateFlow("")
    val marcaQuery: StateFlow<String> = _marcaQuery.asStateFlow()

    private val _modeloQuery = MutableStateFlow("")
    val modeloQuery: StateFlow<String> = _modeloQuery.asStateFlow()

    val todosGrupos: StateFlow<List<Grupo>> = repository.observarGrupos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val todosSubGrupos: StateFlow<List<SubGrupo>> = repository.observarSubGrupos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val todasMarcas: StateFlow<List<Marca>> = repository.observarMarcas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val gruposFiltrados: StateFlow<List<Grupo>> = _grupoQuery
        .flatMapLatest { repository.pesquisarGrupos(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val subGruposFiltrados: StateFlow<List<SubGrupo>> = _subGrupoQuery
        .flatMapLatest { repository.pesquisarSubGrupos(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val materiaisFiltrados: StateFlow<List<Material>> = _materialQuery
        .flatMapLatest { repository.pesquisarMateriais(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val marcasFiltradas: StateFlow<List<Marca>> = _marcaQuery
        .flatMapLatest { repository.pesquisarMarcas(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val modelosFiltrados: StateFlow<List<Modelo>> = _modeloQuery
        .flatMapLatest { repository.pesquisarModelos(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun clearFeedback() { _feedback.value = null }

    fun setGrupoQuery(q: String) { _grupoQuery.value = q }
    fun setSubGrupoQuery(q: String) { _subGrupoQuery.value = q }
    fun setMaterialQuery(q: String) { _materialQuery.value = q }
    fun setMarcaQuery(q: String) { _marcaQuery.value = q }
    fun setModeloQuery(q: String) { _modeloQuery.value = q }

    fun salvarGrupo(id: Long?, descricao: String) {
        if (descricao.isBlank()) {
            _feedback.value = "Informe a descrição do grupo."
            return
        }
        viewModelScope.launch {
            repository.salvarGrupo(id, descricao)
            _feedback.value = if (id == null) "Grupo cadastrado com sucesso!" else "Grupo atualizado com sucesso!"
        }
    }

    fun deletarGrupo(grupo: Grupo) {
        viewModelScope.launch {
            repository.deletarGrupo(grupo)
            _feedback.value = "Grupo removido."
        }
    }

    fun salvarSubGrupo(id: Long?, idGrupo: Int?, descricao: String) {
        if (idGrupo == null || idGrupo <= 0) {
            _feedback.value = "Selecione um grupo."
            return
        }
        if (descricao.isBlank()) {
            _feedback.value = "Informe a descrição do subgrupo."
            return
        }
        viewModelScope.launch {
            repository.salvarSubGrupo(id, idGrupo, descricao)
            _feedback.value = if (id == null) "SubGrupo cadastrado com sucesso!" else "SubGrupo atualizado com sucesso!"
        }
    }

    fun deletarSubGrupo(subGrupo: SubGrupo) {
        viewModelScope.launch {
            repository.deletarSubGrupo(subGrupo)
            _feedback.value = "SubGrupo removido."
        }
    }

    fun salvarMaterial(id: Long?, idSubGrupo: Int?, descricao: String) {
        if (idSubGrupo == null || idSubGrupo <= 0) {
            _feedback.value = "Selecione um subgrupo."
            return
        }
        if (descricao.isBlank()) {
            _feedback.value = "Informe a descrição do material."
            return
        }
        viewModelScope.launch {
            repository.salvarMaterial(id, idSubGrupo, descricao)
            _feedback.value = if (id == null) "Material cadastrado com sucesso!" else "Material atualizado com sucesso!"
        }
    }

    fun deletarMaterial(material: Material) {
        viewModelScope.launch {
            repository.deletarMaterial(material)
            _feedback.value = "Material removido."
        }
    }

    fun salvarMarca(id: Long?, descricao: String) {
        if (descricao.isBlank()) {
            _feedback.value = "Informe a descrição da marca."
            return
        }
        viewModelScope.launch {
            repository.salvarMarca(id, descricao)
            _feedback.value = if (id == null) "Marca cadastrada com sucesso!" else "Marca atualizada com sucesso!"
        }
    }

    fun deletarMarca(marca: Marca) {
        viewModelScope.launch {
            repository.deletarMarca(marca)
            _feedback.value = "Marca removida."
        }
    }

    fun salvarModelo(id: Long?, idMarca: Int?, descricao: String) {
        if (idMarca == null || idMarca <= 0) {
            _feedback.value = "Selecione uma marca."
            return
        }
        if (descricao.isBlank()) {
            _feedback.value = "Informe a descrição do modelo."
            return
        }
        viewModelScope.launch {
            repository.salvarModelo(id, idMarca, descricao)
            _feedback.value = if (id == null) "Modelo cadastrado com sucesso!" else "Modelo atualizado com sucesso!"
        }
    }

    fun deletarModelo(modelo: Modelo) {
        viewModelScope.launch {
            repository.deletarModelo(modelo)
            _feedback.value = "Modelo removido."
        }
    }
}
