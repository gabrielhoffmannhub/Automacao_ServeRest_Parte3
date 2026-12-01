package br.com.serverest.tests;

import br.com.serverest.factories.ProdutoFactory;
import br.com.serverest.factories.UsuarioFactory;
import br.com.serverest.models.Carrinho;
import br.com.serverest.models.Produto;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;

public class CarrinhosTest extends BaseTest {
    @Test
    void deveCriarConsultarECancelarCarrinhoRestaurandoEstoque() {
        String tokenAdmin = autenticar(UsuarioFactory.admin());
        Produto produto = ProdutoFactory.valido();
        String idProduto = cadastrarProduto(produto, tokenAdmin);
        String tokenComprador = autenticar(UsuarioFactory.comum());

        int quantidadeComprada = 2;
        String idCarrinho = cadastrarCarrinho(Carrinho.comProduto(idProduto, quantidadeComprada), tokenComprador);
        api.buscarCarrinho(idCarrinho).then().statusCode(200)
                .body("quantidadeTotal", equalTo(quantidadeComprada))
                .body("precoTotal", equalTo(produto.preco() * quantidadeComprada))
                .body("produtos[0].idProduto", equalTo(idProduto))
                .body(matchesJsonSchemaInClasspath("schemas/carrinho.json"));
        api.buscarProduto(idProduto).then().statusCode(200)
                .body("quantidade", equalTo(produto.quantidade() - quantidadeComprada));

        api.cancelarCompra(tokenComprador).then().statusCode(200)
                .body("message", equalTo("Registro excluído com sucesso. Estoque dos produtos reabastecido"));
        api.buscarProduto(idProduto).then().statusCode(200)
                .body("quantidade", equalTo(produto.quantidade()));
        api.buscarCarrinho(idCarrinho).then().statusCode(400);
    }

    @Test
    void deveConcluirCompraESubtrairEstoque() {
        String tokenAdmin = autenticar(UsuarioFactory.admin());
        Produto produto = ProdutoFactory.valido();
        String idProduto = cadastrarProduto(produto, tokenAdmin);
        String tokenComprador = autenticar(UsuarioFactory.comum());
        int quantidadeComprada = 2;
        String idCarrinho = cadastrarCarrinho(Carrinho.comProduto(idProduto, quantidadeComprada), tokenComprador);

        api.concluirCompra(tokenComprador).then().statusCode(200)
                .body("message", equalTo("Registro excluído com sucesso"));
        api.buscarCarrinho(idCarrinho).then().statusCode(400);
        api.buscarProduto(idProduto).then().statusCode(200)
                .body("quantidade", equalTo(produto.quantidade() - quantidadeComprada));
    }

    @Test
    void naoDeveCriarCarrinhoSemAutenticacao() {
        api.cadastrarCarrinho(Carrinho.comProduto("produto-ficticio", 1), null)
                .then().statusCode(401);
    }

    @Test
    void naoDevePermitirDoisCarrinhosParaMesmoUsuario() {
        String tokenAdmin = autenticar(UsuarioFactory.admin());
        String idProduto = cadastrarProduto(ProdutoFactory.valido(), tokenAdmin);
        String tokenComprador = autenticar(UsuarioFactory.comum());
        cadastrarCarrinho(Carrinho.comProduto(idProduto, 1), tokenComprador);
        api.cadastrarCarrinho(Carrinho.comProduto(idProduto, 1), tokenComprador)
                .then().statusCode(400)
                .body("message", equalTo("Não é permitido ter mais de 1 carrinho"));
    }

    @Test
    void naoDeveCriarCarrinhoSemEstoqueSuficiente() {
        String tokenAdmin = autenticar(UsuarioFactory.admin());
        Produto produto = ProdutoFactory.valido();
        String idProduto = cadastrarProduto(produto, tokenAdmin);
        String tokenComprador = autenticar(UsuarioFactory.comum());
        api.cadastrarCarrinho(Carrinho.comProduto(idProduto, produto.quantidade() + 1), tokenComprador)
                .then().statusCode(400)
                .body("message", equalTo("Produto não possui quantidade suficiente"));
    }

    @Test
    void naoDeveCriarCarrinhoComProdutoInexistente() {
        String tokenComprador = autenticar(UsuarioFactory.comum());
        api.cadastrarCarrinho(Carrinho.comProduto(idInexistente(), 1), tokenComprador)
                .then().statusCode(400)
                .body("message", equalTo("Produto não encontrado"));
    }

    @Test
    void deveFiltrarCarrinhoPeloId() {
        String tokenAdmin = autenticar(UsuarioFactory.admin());
        String idProduto = cadastrarProduto(ProdutoFactory.valido(), tokenAdmin);
        var usuario = UsuarioFactory.validoComPerfil("false");
        String tokenComprador = autenticar(usuario);
        String idCarrinho = cadastrarCarrinho(Carrinho.comProduto(idProduto, 1), tokenComprador);
        api.listarCarrinhos(Map.of("_id", idCarrinho)).then().statusCode(200)
                .body("quantidade", equalTo(1))
                .body("carrinhos._id", hasItem(idCarrinho));
    }

    @Test
    void deveRetornarErroParaCarrinhoInexistente() {
        api.buscarCarrinho(idInexistente())
                .then().statusCode(400)
                .body("message", equalTo("Carrinho não encontrado"));
    }
}
