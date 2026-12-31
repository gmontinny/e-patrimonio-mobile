@file:OptIn(ExperimentalMaterial3Api::class)

package br.gov.mt.saude.cuiaba.e_patrimonio.ui.cadastro

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Grupo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Marca
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Material
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.Modelo
import br.gov.mt.saude.cuiaba.e_patrimonio.data.model.SubGrupo
import br.gov.mt.saude.cuiaba.e_patrimonio.domain.model.RbacPermissions
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.ConfirmActionDialog
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.DropdownSelector
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.EmptyListState
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.components.PendingSyncChip
import br.gov.mt.saude.cuiaba.e_patrimonio.ui.theme.EPatrimonioTheme
import org.jetbrains.compose.ui.tooling.preview.Preview

@Composable
fun GrupoScreen(
    viewModel: CadastroViewModel,
    rbacPermissions: RbacPermissions = RbacPermissions(isOfflineFallback = true),
    onShowMessage: (String) -> Unit
) {
    val feedback by viewModel.feedback.collectAsState()
    LaunchedEffect(feedback) {
        feedback?.let {
            onShowMessage(it)
            viewModel.clearFeedback()
        }
    }

    val query by viewModel.grupoQuery.collectAsState()
    val grupos by viewModel.gruposFiltrados.collectAsState()

    val canInsert = rbacPermissions.canInsert(RbacPermissions.RESOURCE_CATALOGO)
    val canUpdate = rbacPermissions.canUpdate(RbacPermissions.RESOURCE_CATALOGO)
    val canDelete = rbacPermissions.canDelete(RbacPermissions.RESOURCE_CATALOGO)

    GrupoScreenContent(
        query = query,
        grupos = grupos,
        onQueryChange = viewModel::setGrupoQuery,
        onSalvar = viewModel::salvarGrupo,
        onDeletar = viewModel::deletarGrupo,
        canInsert = canInsert,
        canUpdate = canUpdate,
        canDelete = canDelete,
        initialTab = if (canInsert || canUpdate) 0 else 1
    )
}

@Composable
fun GrupoScreenContent(
    query: String,
    grupos: List<Grupo>,
    onQueryChange: (String) -> Unit,
    onSalvar: (Long?, String) -> Unit,
    onDeletar: (Grupo) -> Unit,
    canInsert: Boolean = true,
    canUpdate: Boolean = true,
    canDelete: Boolean = true,
    initialTab: Int = 0
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var descricao by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Grupo?>(null) }
    val canSubmitForm = if (editingId == null) canInsert else canUpdate

    pendingDelete?.let { item ->
        ConfirmActionDialog(
            title = "Excluir Grupo",
            message = "Deseja remover o grupo \"${item.descgrupo}\"?",
            confirmText = "Excluir",
            isDestructive = true,
            onConfirm = {
                onDeletar(item)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Cadastro") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Pesquisa (${grupos.size})") })
        }

        if (selectedTab == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (editingId == null) "Novo Grupo" else "Editando Grupo #$editingId",
                    style = MaterialTheme.typography.titleMedium
                )
                if (!canSubmitForm) {
                    ReadOnlyCatalogoNotice()
                }
                OutlinedTextField(
                    value = descricao,
                    onValueChange = { descricao = it },
                    label = { Text("Descrição do Grupo") },
                    enabled = canSubmitForm,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            onSalvar(editingId, descricao)
                            if (descricao.isNotBlank()) {
                                editingId = null
                                descricao = ""
                            }
                        },
                        enabled = canSubmitForm,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (editingId == null) "Salvar" else "Atualizar")
                    }
                    OutlinedButton(
                        onClick = {
                            editingId = null
                            descricao = ""
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Limpar")
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text("Pesquisar grupo") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (grupos.isEmpty()) {
                    EmptyListState("Nenhum grupo encontrado.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(grupos, key = { it.idgrupo }) { item ->
                            CadastroItemCard(
                                title = item.descgrupo,
                                subtitle = "Código: ${item.idgrupo}",
                                isPending = item.flag == 1,
                                canEdit = canUpdate,
                                canDelete = canDelete,
                                onEdit = {
                                    editingId = item.idgrupo
                                    descricao = item.descgrupo
                                    selectedTab = 0
                                },
                                onDelete = { pendingDelete = item }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SubGrupoScreen(
    viewModel: CadastroViewModel,
    rbacPermissions: RbacPermissions = RbacPermissions(isOfflineFallback = true),
    onShowMessage: (String) -> Unit
) {
    val feedback by viewModel.feedback.collectAsState()
    LaunchedEffect(feedback) {
        feedback?.let {
            onShowMessage(it)
            viewModel.clearFeedback()
        }
    }

    val grupos by viewModel.todosGrupos.collectAsState()
    val query by viewModel.subGrupoQuery.collectAsState()
    val subGrupos by viewModel.subGruposFiltrados.collectAsState()

    val canInsert = rbacPermissions.canInsert(RbacPermissions.RESOURCE_CATALOGO)
    val canUpdate = rbacPermissions.canUpdate(RbacPermissions.RESOURCE_CATALOGO)
    val canDelete = rbacPermissions.canDelete(RbacPermissions.RESOURCE_CATALOGO)

    SubGrupoScreenContent(
        grupos = grupos,
        query = query,
        subGrupos = subGrupos,
        onQueryChange = viewModel::setSubGrupoQuery,
        onSalvar = viewModel::salvarSubGrupo,
        onDeletar = viewModel::deletarSubGrupo,
        canInsert = canInsert,
        canUpdate = canUpdate,
        canDelete = canDelete,
        initialTab = if (canInsert || canUpdate) 0 else 1
    )
}

@Composable
fun SubGrupoScreenContent(
    grupos: List<Grupo>,
    query: String,
    subGrupos: List<SubGrupo>,
    onQueryChange: (String) -> Unit,
    onSalvar: (Long?, Int?, String) -> Unit,
    onDeletar: (SubGrupo) -> Unit,
    canInsert: Boolean = true,
    canUpdate: Boolean = true,
    canDelete: Boolean = true,
    initialTab: Int = 0
) {
    val grupoMap = remember(grupos) { grupos.associateBy { it.idgrupo.toInt() } }

    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var selectedGrupo by remember { mutableStateOf<Grupo?>(null) }
    var descricao by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<SubGrupo?>(null) }
    val canSubmitForm = if (editingId == null) canInsert else canUpdate

    pendingDelete?.let { item ->
        ConfirmActionDialog(
            title = "Excluir SubGrupo",
            message = "Deseja remover o subgrupo \"${item.descsubgrupo}\"?",
            confirmText = "Excluir",
            isDestructive = true,
            onConfirm = {
                onDeletar(item)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Cadastro") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Pesquisa (${subGrupos.size})") })
        }

        if (selectedTab == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (editingId == null) "Novo SubGrupo" else "Editando SubGrupo #$editingId",
                    style = MaterialTheme.typography.titleMedium
                )
                if (!canSubmitForm) {
                    ReadOnlyCatalogoNotice()
                }
                DropdownSelector(
                    label = "Grupo",
                    items = grupos,
                    selectedItem = selectedGrupo,
                    itemLabel = { it.descgrupo },
                    onItemSelected = { selectedGrupo = it },
                    enabled = canSubmitForm
                )
                OutlinedTextField(
                    value = descricao,
                    onValueChange = { descricao = it },
                    label = { Text("Descrição do SubGrupo") },
                    enabled = canSubmitForm,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val grupoId = selectedGrupo?.idgrupo?.toInt()
                            onSalvar(editingId, grupoId, descricao)
                            if (grupoId != null && descricao.isNotBlank()) {
                                editingId = null
                                descricao = ""
                                selectedGrupo = null
                            }
                        },
                        enabled = canSubmitForm,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (editingId == null) "Salvar" else "Atualizar")
                    }
                    OutlinedButton(
                        onClick = {
                            editingId = null
                            descricao = ""
                            selectedGrupo = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Limpar")
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text("Pesquisar subgrupo") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (subGrupos.isEmpty()) {
                    EmptyListState("Nenhum subgrupo encontrado.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(subGrupos, key = { it.idsubgrupo }) { item ->
                            val nomeGrupo = grupoMap[item.idgrupo]?.descgrupo ?: "Grupo #${item.idgrupo}"
                            CadastroItemCard(
                                title = item.descsubgrupo,
                                subtitle = "Código: ${item.idsubgrupo} • $nomeGrupo",
                                isPending = item.flag == 1,
                                canEdit = canUpdate,
                                canDelete = canDelete,
                                onEdit = {
                                    editingId = item.idsubgrupo
                                    selectedGrupo = grupoMap[item.idgrupo]
                                    descricao = item.descsubgrupo
                                    selectedTab = 0
                                },
                                onDelete = { pendingDelete = item }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MaterialScreen(
    viewModel: CadastroViewModel,
    rbacPermissions: RbacPermissions = RbacPermissions(isOfflineFallback = true),
    onShowMessage: (String) -> Unit
) {
    val feedback by viewModel.feedback.collectAsState()
    LaunchedEffect(feedback) {
        feedback?.let {
            onShowMessage(it)
            viewModel.clearFeedback()
        }
    }

    val grupos by viewModel.todosGrupos.collectAsState()
    val todosSubGrupos by viewModel.todosSubGrupos.collectAsState()
    val query by viewModel.materialQuery.collectAsState()
    val materiais by viewModel.materiaisFiltrados.collectAsState()

    val canInsert = rbacPermissions.canInsert(RbacPermissions.RESOURCE_CATALOGO)
    val canUpdate = rbacPermissions.canUpdate(RbacPermissions.RESOURCE_CATALOGO)
    val canDelete = rbacPermissions.canDelete(RbacPermissions.RESOURCE_CATALOGO)

    MaterialScreenContent(
        grupos = grupos,
        todosSubGrupos = todosSubGrupos,
        query = query,
        materiais = materiais,
        onQueryChange = viewModel::setMaterialQuery,
        onSalvar = viewModel::salvarMaterial,
        onDeletar = viewModel::deletarMaterial,
        canInsert = canInsert,
        canUpdate = canUpdate,
        canDelete = canDelete,
        initialTab = if (canInsert || canUpdate) 0 else 1
    )
}

@Composable
fun MaterialScreenContent(
    grupos: List<Grupo>,
    todosSubGrupos: List<SubGrupo>,
    query: String,
    materiais: List<Material>,
    onQueryChange: (String) -> Unit,
    onSalvar: (Long?, Int?, String) -> Unit,
    onDeletar: (Material) -> Unit,
    canInsert: Boolean = true,
    canUpdate: Boolean = true,
    canDelete: Boolean = true,
    initialTab: Int = 0
) {
    val subGrupoMap = remember(todosSubGrupos) { todosSubGrupos.associateBy { it.idsubgrupo.toInt() } }
    val grupoMap = remember(grupos) { grupos.associateBy { it.idgrupo.toInt() } }

    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var selectedGrupo by remember { mutableStateOf<Grupo?>(null) }
    var selectedSubGrupo by remember { mutableStateOf<SubGrupo?>(null) }
    var descricao by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Material?>(null) }
    val canSubmitForm = if (editingId == null) canInsert else canUpdate

    val subGruposDoGrupo = remember(selectedGrupo, todosSubGrupos) {
        val gId = selectedGrupo?.idgrupo?.toInt()
        if (gId == null) todosSubGrupos else todosSubGrupos.filter { it.idgrupo == gId }
    }

    pendingDelete?.let { item ->
        ConfirmActionDialog(
            title = "Excluir Material",
            message = "Deseja remover o material \"${item.descmaterial}\"?",
            confirmText = "Excluir",
            isDestructive = true,
            onConfirm = {
                onDeletar(item)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Cadastro") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Pesquisa (${materiais.size})") })
        }

        if (selectedTab == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (editingId == null) "Novo Material" else "Editando Material #$editingId",
                    style = MaterialTheme.typography.titleMedium
                )
                if (!canSubmitForm) {
                    ReadOnlyCatalogoNotice()
                }
                DropdownSelector(
                    label = "Grupo (filtro)",
                    items = grupos,
                    selectedItem = selectedGrupo,
                    itemLabel = { it.descgrupo },
                    onItemSelected = {
                        selectedGrupo = it
                        selectedSubGrupo = null
                    },
                    enabled = canSubmitForm
                )
                DropdownSelector(
                    label = "SubGrupo",
                    items = subGruposDoGrupo,
                    selectedItem = selectedSubGrupo,
                    itemLabel = { it.descsubgrupo },
                    onItemSelected = { selectedSubGrupo = it },
                    enabled = canSubmitForm
                )
                OutlinedTextField(
                    value = descricao,
                    onValueChange = { descricao = it },
                    label = { Text("Descrição do Material") },
                    enabled = canSubmitForm,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val sgId = selectedSubGrupo?.idsubgrupo?.toInt()
                            onSalvar(editingId, sgId, descricao)
                            if (sgId != null && descricao.isNotBlank()) {
                                editingId = null
                                descricao = ""
                                selectedGrupo = null
                                selectedSubGrupo = null
                            }
                        },
                        enabled = canSubmitForm,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (editingId == null) "Salvar" else "Atualizar")
                    }
                    OutlinedButton(
                        onClick = {
                            editingId = null
                            descricao = ""
                            selectedGrupo = null
                            selectedSubGrupo = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Limpar")
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text("Pesquisar material") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (materiais.isEmpty()) {
                    EmptyListState("Nenhum material encontrado.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(materiais, key = { it.idmaterial }) { item ->
                            val sg = subGrupoMap[item.idsubgrupo]
                            val nomeSg = sg?.descsubgrupo ?: "SubGrupo #${item.idsubgrupo}"
                            CadastroItemCard(
                                title = item.descmaterial,
                                subtitle = "Código: ${item.idmaterial} • $nomeSg",
                                isPending = item.flag == 1,
                                canEdit = canUpdate,
                                canDelete = canDelete,
                                onEdit = {
                                    editingId = item.idmaterial
                                    selectedSubGrupo = sg
                                    selectedGrupo = sg?.let { grupoMap[it.idgrupo] }
                                    descricao = item.descmaterial
                                    selectedTab = 0
                                },
                                onDelete = { pendingDelete = item }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MarcaScreen(
    viewModel: CadastroViewModel,
    rbacPermissions: RbacPermissions = RbacPermissions(isOfflineFallback = true),
    onShowMessage: (String) -> Unit
) {
    val feedback by viewModel.feedback.collectAsState()
    LaunchedEffect(feedback) {
        feedback?.let {
            onShowMessage(it)
            viewModel.clearFeedback()
        }
    }

    val query by viewModel.marcaQuery.collectAsState()
    val marcas by viewModel.marcasFiltradas.collectAsState()

    val canInsert = rbacPermissions.canInsert(RbacPermissions.RESOURCE_CATALOGO)
    val canUpdate = rbacPermissions.canUpdate(RbacPermissions.RESOURCE_CATALOGO)
    val canDelete = rbacPermissions.canDelete(RbacPermissions.RESOURCE_CATALOGO)

    MarcaScreenContent(
        query = query,
        marcas = marcas,
        onQueryChange = viewModel::setMarcaQuery,
        onSalvar = viewModel::salvarMarca,
        onDeletar = viewModel::deletarMarca,
        canInsert = canInsert,
        canUpdate = canUpdate,
        canDelete = canDelete,
        initialTab = if (canInsert || canUpdate) 0 else 1
    )
}

@Composable
fun MarcaScreenContent(
    query: String,
    marcas: List<Marca>,
    onQueryChange: (String) -> Unit,
    onSalvar: (Long?, String) -> Unit,
    onDeletar: (Marca) -> Unit,
    canInsert: Boolean = true,
    canUpdate: Boolean = true,
    canDelete: Boolean = true,
    initialTab: Int = 0
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var descricao by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Marca?>(null) }
    val canSubmitForm = if (editingId == null) canInsert else canUpdate

    pendingDelete?.let { item ->
        ConfirmActionDialog(
            title = "Excluir Marca",
            message = "Deseja remover a marca \"${item.descmarca}\"?",
            confirmText = "Excluir",
            isDestructive = true,
            onConfirm = {
                onDeletar(item)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Cadastro") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Pesquisa (${marcas.size})") })
        }

        if (selectedTab == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (editingId == null) "Nova Marca" else "Editando Marca #$editingId",
                    style = MaterialTheme.typography.titleMedium
                )
                if (!canSubmitForm) {
                    ReadOnlyCatalogoNotice()
                }
                OutlinedTextField(
                    value = descricao,
                    onValueChange = { descricao = it },
                    label = { Text("Descrição da Marca") },
                    enabled = canSubmitForm,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            onSalvar(editingId, descricao)
                            if (descricao.isNotBlank()) {
                                editingId = null
                                descricao = ""
                            }
                        },
                        enabled = canSubmitForm,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (editingId == null) "Salvar" else "Atualizar")
                    }
                    OutlinedButton(
                        onClick = {
                            editingId = null
                            descricao = ""
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Limpar")
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text("Pesquisar marca") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (marcas.isEmpty()) {
                    EmptyListState("Nenhuma marca encontrada.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(marcas, key = { it.idmarca }) { item ->
                            CadastroItemCard(
                                title = item.descmarca,
                                subtitle = "Código: ${item.idmarca}",
                                isPending = item.flag == 1,
                                canEdit = canUpdate,
                                canDelete = canDelete,
                                onEdit = {
                                    editingId = item.idmarca
                                    descricao = item.descmarca
                                    selectedTab = 0
                                },
                                onDelete = { pendingDelete = item }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ModeloScreen(
    viewModel: CadastroViewModel,
    rbacPermissions: RbacPermissions = RbacPermissions(isOfflineFallback = true),
    onShowMessage: (String) -> Unit
) {
    val feedback by viewModel.feedback.collectAsState()
    LaunchedEffect(feedback) {
        feedback?.let {
            onShowMessage(it)
            viewModel.clearFeedback()
        }
    }

    val marcas by viewModel.todasMarcas.collectAsState()
    val query by viewModel.modeloQuery.collectAsState()
    val modelos by viewModel.modelosFiltrados.collectAsState()

    val canInsert = rbacPermissions.canInsert(RbacPermissions.RESOURCE_CATALOGO)
    val canUpdate = rbacPermissions.canUpdate(RbacPermissions.RESOURCE_CATALOGO)
    val canDelete = rbacPermissions.canDelete(RbacPermissions.RESOURCE_CATALOGO)

    ModeloScreenContent(
        marcas = marcas,
        query = query,
        modelos = modelos,
        onQueryChange = viewModel::setModeloQuery,
        onSalvar = viewModel::salvarModelo,
        onDeletar = viewModel::deletarModelo,
        canInsert = canInsert,
        canUpdate = canUpdate,
        canDelete = canDelete,
        initialTab = if (canInsert || canUpdate) 0 else 1
    )
}

@Composable
fun ModeloScreenContent(
    marcas: List<Marca>,
    query: String,
    modelos: List<Modelo>,
    onQueryChange: (String) -> Unit,
    onSalvar: (Long?, Int?, String) -> Unit,
    onDeletar: (Modelo) -> Unit,
    canInsert: Boolean = true,
    canUpdate: Boolean = true,
    canDelete: Boolean = true,
    initialTab: Int = 0
) {
    val marcaMap = remember(marcas) { marcas.associateBy { it.idmarca.toInt() } }

    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var editingId by remember { mutableStateOf<Long?>(null) }
    var selectedMarca by remember { mutableStateOf<Marca?>(null) }
    var descricao by remember { mutableStateOf("") }
    var pendingDelete by remember { mutableStateOf<Modelo?>(null) }
    val canSubmitForm = if (editingId == null) canInsert else canUpdate

    pendingDelete?.let { item ->
        ConfirmActionDialog(
            title = "Excluir Modelo",
            message = "Deseja remover o modelo \"${item.descmodelo}\"?",
            confirmText = "Excluir",
            isDestructive = true,
            onConfirm = {
                onDeletar(item)
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Cadastro") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Pesquisa (${modelos.size})") })
        }

        if (selectedTab == 0) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (editingId == null) "Novo Modelo" else "Editando Modelo #$editingId",
                    style = MaterialTheme.typography.titleMedium
                )
                if (!canSubmitForm) {
                    ReadOnlyCatalogoNotice()
                }
                DropdownSelector(
                    label = "Marca",
                    items = marcas,
                    selectedItem = selectedMarca,
                    itemLabel = { it.descmarca },
                    onItemSelected = { selectedMarca = it },
                    enabled = canSubmitForm
                )
                OutlinedTextField(
                    value = descricao,
                    onValueChange = { descricao = it },
                    label = { Text("Descrição do Modelo") },
                    enabled = canSubmitForm,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            val marcaId = selectedMarca?.idmarca?.toInt()
                            onSalvar(editingId, marcaId, descricao)
                            if (marcaId != null && descricao.isNotBlank()) {
                                editingId = null
                                descricao = ""
                                selectedMarca = null
                            }
                        },
                        enabled = canSubmitForm,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (editingId == null) "Salvar" else "Atualizar")
                    }
                    OutlinedButton(
                        onClick = {
                            editingId = null
                            descricao = ""
                            selectedMarca = null
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Limpar")
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = { Text("Pesquisar modelo") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (modelos.isEmpty()) {
                    EmptyListState("Nenhum modelo encontrado.")
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(modelos, key = { it.idmodelo }) { item ->
                            val nomeMarca = marcaMap[item.idmarca]?.descmarca ?: "Marca #${item.idmarca}"
                            CadastroItemCard(
                                title = item.descmodelo,
                                subtitle = "Código: ${item.idmodelo} • $nomeMarca",
                                isPending = item.flag == 1,
                                canEdit = canUpdate,
                                canDelete = canDelete,
                                onEdit = {
                                    editingId = item.idmodelo
                                    selectedMarca = marcaMap[item.idmarca]
                                    descricao = item.descmodelo
                                    selectedTab = 0
                                },
                                onDelete = { pendingDelete = item }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadOnlyCatalogoNotice() {
    Text(
        text = "Modo somente leitura: seu perfil não possui permissão RBAC de criação/alteração no catálogo.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun CadastroItemCard(
    title: String,
    subtitle: String,
    isPending: Boolean,
    canEdit: Boolean = true,
    canDelete: Boolean = true,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (isPending) {
                    Spacer(Modifier.height(4.dp))
                    PendingSyncChip()
                }
            }
            if (canEdit) {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Editar", tint = MaterialTheme.colorScheme.primary)
                }
            }
            if (canDelete) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Excluir", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Preview
@Composable
private fun GrupoScreenPreview() {
    EPatrimonioTheme {
        GrupoScreenContent(
            query = "",
            grupos = listOf(Grupo(1, "INFORMÁTICA", flag = 1), Grupo(2, "MOBILIÁRIO")),
            onQueryChange = {},
            onSalvar = { _, _ -> },
            onDeletar = {}
        )
    }
}

@Preview
@Composable
private fun SubGrupoScreenPreview() {
    EPatrimonioTheme {
        SubGrupoScreenContent(
            grupos = listOf(Grupo(1, "INFORMÁTICA")),
            query = "",
            subGrupos = listOf(SubGrupo(1, 1, "COMPUTADORES", flag = 1)),
            onQueryChange = {},
            onSalvar = { _, _, _ -> },
            onDeletar = {}
        )
    }
}

@Preview
@Composable
private fun MaterialScreenPreview() {
    EPatrimonioTheme {
        MaterialScreenContent(
            grupos = listOf(Grupo(1, "INFORMÁTICA")),
            todosSubGrupos = listOf(SubGrupo(1, 1, "COMPUTADORES")),
            query = "",
            materiais = listOf(Material(1, 1, "NOTEBOOK", flag = 1)),
            onQueryChange = {},
            onSalvar = { _, _, _ -> },
            onDeletar = {}
        )
    }
}

@Preview
@Composable
private fun MarcaScreenPreview() {
    EPatrimonioTheme {
        MarcaScreenContent(
            query = "",
            marcas = listOf(Marca(1, "DELL", flag = 1), Marca(2, "LENOVO")),
            onQueryChange = {},
            onSalvar = { _, _ -> },
            onDeletar = {}
        )
    }
}

@Preview
@Composable
private fun ModeloScreenPreview() {
    EPatrimonioTheme {
        ModeloScreenContent(
            marcas = listOf(Marca(1, "DELL")),
            query = "",
            modelos = listOf(Modelo(1, 1, "LATITUDE 5440", flag = 1)),
            onQueryChange = {},
            onSalvar = { _, _, _ -> },
            onDeletar = {}
        )
    }
}
