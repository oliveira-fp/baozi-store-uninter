package br.com.baozistore.controller;

import java.net.URI;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import br.com.baozistore.model.Pedido;
import br.com.baozistore.repository.ClienteRepository;
import br.com.baozistore.repository.PedidoRepository;
import br.com.baozistore.repository.ProdutoRepository;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/pedidos")
public class PedidoController {

	private final PedidoRepository pedidoRepository;
	private final ClienteRepository clienteRepository;
	private final ProdutoRepository produtoRepository;

	public PedidoController(PedidoRepository pedidoRepository, ClienteRepository clienteRepository,
			ProdutoRepository produtoRepository) {
		this.pedidoRepository = pedidoRepository;
		this.clienteRepository = clienteRepository;
		this.produtoRepository = produtoRepository;
	}

	@PostMapping
	public ResponseEntity<Pedido> criar(@Valid @RequestBody Pedido pedido) {
		// Pedido guarda só os ids (como no DER), então a existência é verificada aqui.
		if (!clienteRepository.existsById(pedido.getClienteId())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Cliente não encontrado: id " + pedido.getClienteId());
		}
		if (!produtoRepository.existsById(pedido.getProdutoId())) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
					"Produto não encontrado: id " + pedido.getProdutoId());
		}
		pedido.setId(null); // o id é sempre gerado pelo banco; ignora o que vier no JSON
		Pedido salvo = pedidoRepository.save(pedido);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}").buildAndExpand(salvo.getId()).toUri();
		return ResponseEntity.created(location).body(salvo);
	}

	@GetMapping("/{id}")
	public Pedido buscarPorId(@PathVariable Long id) {
		return pedidoRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado: id " + id));
	}

	@GetMapping
	public List<Pedido> listar() {
		return pedidoRepository.findAll();
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> apagar(@PathVariable Long id) {
		if (!pedidoRepository.existsById(id)) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido não encontrado: id " + id);
		}
		pedidoRepository.deleteById(id);
		return ResponseEntity.noContent().build();
	}
}
