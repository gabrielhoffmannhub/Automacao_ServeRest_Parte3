package br.com.serverest.tests;

import br.com.serverest.factories.ProdutoFactory;
import br.com.serverest.factories.UsuarioFactory;
import br.com.serverest.models.Produto;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.*;

public class ProdutosTest extends BaseTest {
    @Test
    void deveCadastrarEConsultarProduto() {
        String tokenAdmin = autenticar(UsuarioFactory.admin());
        Produto produto = ProdutoFactory.valido();
        String id = cadastrarProduto(produto, tokenAdmin);
        api.buscarProduto(id).then().statusCode(200)
                .body("nome", equalTo(produto.nome()))
                .body("preco", equalTo(produto.preco()))
                .body("quantidade", equalTo(produto.quantidade()))
                .body(matchesJsonSchemaInClasspath("schemas/produto.json"));
    }

    @Test
    void naoDeveCadastrarProdutoComNomeDuplicado() {
        String tokenAdmin = autenticar(UsuarioFactory.admin());
        Produto produto = ProdutoFactory.valido();
        cadastrarProduto(produto, tokenAdmin);
        api.cadastrarProduto(produto, tokenAdmin).then().statusCode(400)
                .body("message", equalTo("Já existe produto com esse nome"));
    }

    @Test
    void naoDeveCadastrarProdutoSemAutenticacao() {
        api.cadastrarProduto(ProdutoFactory.valido(), null)
                .then().statusCode(401);
    }

    @Test
    void naoDeveCadastrarProdutoComoUsuarioComum() {
        String tokenUsuario = autenticar(UsuarioFactory.comum());
        api.cadastrarProduto(ProdutoFactory.valido(), tokenUsuario).then().statusCode(403)
                .body("message", equalTo("Rota exclusiva para administradores"));
    }

    @Test
    void deveAtualizarProduto() {
        String tokenAdmin = autenticar(UsuarioFactory.admin());
        String id = cadastrarProduto(ProdutoFactory.valido(), tokenAdmin);
        Produto atualizado = ProdutoFactory.valido();
        api.atualizarProduto(id, atualizado, tokenAdmin).then().statusCode(200)
                .body("message", equalTo("Registro alterado com sucesso"));
        api.buscarProduto(id).then().statusCode(200)
                .body("nome", equalTo(atualizado.nome()))
                .body("preco", equalTo(atualizado.preco()));
    }

    @Test
    void deveExcluirProduto() {
        String tokenAdmin = autenticar(UsuarioFactory.admin());
        String id = cadastrarProduto(ProdutoFactory.valido(), tokenAdmin);
        api.excluirProduto(id, tokenAdmin).then().statusCode(200)
                .body("message", equalTo("Registro excluído com sucesso"));
        api.buscarProduto(id).then().statusCode(400);
    }

    @Test
    void deveRetornarErroParaProdutoInexistente() {
        api.buscarProduto(idInexistente())
                .then().statusCode(400)
                .body("message", equalTo("Produto não encontrado"));
    }

    @Test
    void deveFiltrarProdutosPorNome() {
        String tokenAdmin = autenticar(UsuarioFactory.admin());
        Produto produto = ProdutoFactory.valido();
        cadastrarProduto(produto, tokenAdmin);
        api.listarProdutos(Map.of("nome", produto.nome())).then().statusCode(200)
                .body("quantidade", equalTo(1))
                .body("produtos.nome", hasItem(produto.nome()));
    }

    @Test
    void naoDevePermitirUsuarioComumAtualizarProduto() {
        String tokenAdmin = autenticar(UsuarioFactory.admin());
        String idProduto = cadastrarProduto(ProdutoFactory.valido(), tokenAdmin);
        String tokenUsuario = autenticar(UsuarioFactory.comum());

        api.atualizarProduto(idProduto, ProdutoFactory.valido(), tokenUsuario)
                .then().statusCode(403)
                .body("message", equalTo("Rota exclusiva para administradores"));
    }

    @Test
    void naoDevePermitirUsuarioComumExcluirProduto() {
        String tokenAdmin = autenticar(UsuarioFactory.admin());
        String idProduto = cadastrarProduto(ProdutoFactory.valido(), tokenAdmin);
        String tokenUsuario = autenticar(UsuarioFactory.comum());

        api.excluirProduto(idProduto, tokenUsuario)
                .then().statusCode(403)
                .body("message", equalTo("Rota exclusiva para administradores"));
    }

    @Test
    void naoDevePermitirTokenInvalidoCadastrarProduto() {
        api.cadastrarProduto(ProdutoFactory.valido(), "Bearer abc123")
                .then().statusCode(401);
    }

    @Test
    void naoDeveExcluirProdutoEmCarrinho() {
        String tokenAdmin = autenticar(UsuarioFactory.admin());
        String idProduto = cadastrarProduto(ProdutoFactory.valido(), tokenAdmin);
        String tokenComprador = autenticar(UsuarioFactory.comum());
        cadastrarCarrinho(br.com.serverest.models.Carrinho.comProduto(idProduto, 1), tokenComprador);

        api.excluirProduto(idProduto, tokenAdmin).then().statusCode(400);
    }
}
