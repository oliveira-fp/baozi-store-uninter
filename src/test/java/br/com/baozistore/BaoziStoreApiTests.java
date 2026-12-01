package br.com.baozistore;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

/** Percorre o fluxo completo da API (cliente -> produto -> pedido) usando H2 (perfil "test"). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BaoziStoreApiTests {

	@Autowired
	private MockMvc mockMvc;

	private ResultActions postJson(String url, String json) throws Exception {
		return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private long idDe(ResultActions resposta) throws Exception {
		String corpo = resposta.andReturn().getResponse().getContentAsString();
		Matcher m = Pattern.compile("\"id\":(\\d+)").matcher(corpo);
		if (!m.find()) {
			throw new AssertionError("id nao encontrado em: " + corpo);
		}
		return Long.parseLong(m.group(1));
	}

	@Test
	void fluxoCompletoDeClienteProdutoEPedido() throws Exception {
		// POST cliente (clienteDesde omitido -> data de hoje)
		ResultActions criarCliente = postJson("/clientes", "{\"nome\":\"Aluno123456\"}")
				.andExpect(status().isCreated())
				.andExpect(header().exists("Location"))
				.andExpect(jsonPath("$.nome").value("Aluno123456"))
				.andExpect(jsonPath("$.clienteDesde").isNotEmpty());
		long clienteId = idDe(criarCliente);

		// POST produto
		ResultActions criarProduto = postJson("/produtos",
				"{\"nome\":\"Baozi de Carne\",\"preco\":8.50,\"estoque\":true}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.preco").value(8.5))
				.andExpect(jsonPath("$.estoque").value(true));
		long produtoId = idDe(criarProduto);

		// POST pedido (um id enviado no corpo deve ser ignorado)
		ResultActions criarPedido = postJson("/pedidos", "{\"id\":999999,\"clienteId\":" + clienteId
				+ ",\"produtoId\":" + produtoId + ",\"quantidade\":3}")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.clienteId").value(clienteId))
				.andExpect(jsonPath("$.produtoId").value(produtoId))
				.andExpect(jsonPath("$.quantidade").value(3));
		long pedidoId = idDe(criarPedido);
		if (pedidoId == 999999) {
			throw new AssertionError("o id enviado no corpo nao deveria ser aproveitado");
		}

		// GET geral e GET por id
		mockMvc.perform(get("/clientes")).andExpect(status().isOk()).andExpect(jsonPath("$[0].nome").exists());
		mockMvc.perform(get("/produtos")).andExpect(status().isOk()).andExpect(jsonPath("$[0].nome").exists());
		mockMvc.perform(get("/pedidos")).andExpect(status().isOk()).andExpect(jsonPath("$[0].quantidade").exists());
		mockMvc.perform(get("/clientes/" + clienteId)).andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Aluno123456"));
		mockMvc.perform(get("/produtos/" + produtoId)).andExpect(status().isOk())
				.andExpect(jsonPath("$.nome").value("Baozi de Carne"));
		mockMvc.perform(get("/pedidos/" + pedidoId)).andExpect(status().isOk())
				.andExpect(jsonPath("$.quantidade").value(3));

		// Cliente e produto com pedido nao podem ser apagados
		mockMvc.perform(delete("/clientes/" + clienteId)).andExpect(status().isConflict());
		mockMvc.perform(delete("/produtos/" + produtoId)).andExpect(status().isConflict());

		// DELETE na ordem correta: pedido, cliente, produto
		mockMvc.perform(delete("/pedidos/" + pedidoId)).andExpect(status().isNoContent());
		mockMvc.perform(get("/pedidos/" + pedidoId)).andExpect(status().isNotFound());
		mockMvc.perform(delete("/clientes/" + clienteId)).andExpect(status().isNoContent());
		mockMvc.perform(delete("/produtos/" + produtoId)).andExpect(status().isNoContent());
	}

	@Test
	void rejeitaDadosInvalidosEReferenciasInexistentes() throws Exception {
		postJson("/clientes", "{\"nome\":\"\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.nome").exists());
		postJson("/produtos", "{\"nome\":\"Baozi\",\"preco\":-1}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.preco").exists())
				.andExpect(jsonPath("$.campos.estoque").exists());
		postJson("/pedidos", "{\"clienteId\":1,\"produtoId\":1,\"quantidade\":0}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.campos.quantidade").exists());
		postJson("/clientes", "{nome:")
				.andExpect(status().isBadRequest());
		postJson("/pedidos", "{\"clienteId\":987654,\"produtoId\":987654,\"quantidade\":1}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.erro").value("Cliente não encontrado: id 987654"));

		mockMvc.perform(get("/clientes/987654")).andExpect(status().isNotFound());
		mockMvc.perform(delete("/pedidos/987654")).andExpect(status().isNotFound());
	}
}
