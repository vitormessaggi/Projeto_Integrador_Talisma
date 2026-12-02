// Fixture HTTP apenas para UI: contas fictícias e sessões/contatos descartáveis em memória.
import { createServer } from "node:http";
import { randomBytes } from "node:crypto";
const imovel = { id: 1, titulo: "Casa fictícia para teste de privacidade", bairro: "Centro", cidade: "Cidade Teste", uf: "SP", tipo: "CASA", quartos: 2, banheiros: 1, vagas: 1, areaTotal: 80, fotos: [], ofertas: [{ id: 1, finalidade: "VENDA", preco: 250000 }] };
const sessoes = new Map();
const contatos = [];
const pagina = itens => ({ itens, pagina: 0, tamanho: 100, totalElementos: itens.length, totalPaginas: itens.length ? 1 : 0 });
async function corpo(req) {
  let body = "";
  for await (const parte of req) body += parte;
  return JSON.parse(body);
}
function tokens(usuario) {
  const sessao = { accessToken: randomBytes(32).toString("base64url"), refreshToken: randomBytes(32).toString("base64url"), expiresIn: 900, usuario };
  sessoes.set(sessao.accessToken, sessao);
  return sessao;
}
createServer(async (req, res) => {
  res.setHeader("Content-Type", "application/json");
  if (req.url === "/health") return res.end('{}');
  if (req.url === "/api/v1/imoveis/1") return res.end(JSON.stringify({ imovel, descricao: "Imóvel fictício de teste.", latitude: -23.55, longitude: -46.63 }));
  if (req.url?.startsWith("/api/v1/imoveis/filtros")) return res.end(JSON.stringify({ tipos: ["CASA"], cidades: ["Cidade Teste"] }));
  if (req.url?.startsWith("/api/v1/imoveis?")) return res.end(JSON.stringify({ itens: [], pagina: 0, tamanho: 10, totalElementos: 0, totalPaginas: 0 }));
  if (req.method === "POST" && req.url === "/api/v1/auth/login") {
    const { email, senha } = await corpo(req);
    const perfil = email === "corretor@fixture.test" ? "CORRETOR" : email === "cliente@fixture.test" ? "CLIENTE" : "";
    if (perfil && senha === "AcessoTeste123") {
      return res.end(JSON.stringify(tokens({ id: perfil === "CLIENTE" ? 101 : 102, nome: perfil === "CLIENTE" ? "Cliente fictício" : "Corretor fictício", email, perfil })));
    }
  }
  if (req.method === "POST" && ["/api/v1/auth/logout", "/api/v1/auth/renovar"].includes(req.url)) {
    const { refreshToken } = await corpo(req);
    const antiga = [...sessoes.values()].find(sessao => sessao.refreshToken === refreshToken);
    if (antiga) {
      sessoes.delete(antiga.accessToken);
      if (req.url.endsWith("/renovar")) return res.end(JSON.stringify(tokens(antiga.usuario)));
      res.statusCode = 204;
      return res.end();
    }
  }
  const sessao = sessoes.get(req.headers.authorization?.replace(/^Bearer /, ""));
  if (sessao) {
    if (req.url === "/api/v1/usuarios/me") return res.end(JSON.stringify(sessao.usuario));
    if (req.method === "GET" && req.url?.startsWith("/api/v1/leads")) return res.end(JSON.stringify(pagina(contatos)));
    if (req.method === "GET" && req.url?.startsWith("/api/v1/visitas")) return res.end(JSON.stringify(pagina([])));
    if (req.method === "GET" && req.url?.startsWith("/api/v1/gestao/imoveis") && sessao.usuario.perfil === "CORRETOR") return res.end(JSON.stringify(pagina([])));
    if (req.method === "POST" && req.url === "/api/v1/leads" && sessao.usuario.perfil === "CLIENTE") {
      const dados = await corpo(req);
      const lead = { ...dados, id: contatos.length + 1, clienteId: 101, corretorId: 102, status: "NOVO" };
      contatos.push(lead);
      res.statusCode = 201;
      return res.end(JSON.stringify(lead));
    }
  }
  if (req.headers.authorization === "Bearer e2e-corretor") {
    if (req.url === "/api/v1/usuarios/me") return res.end(JSON.stringify({ id: 2, nome: "Corretor fictício", perfil: "CORRETOR" }));
    if (req.method === "GET" && req.url?.startsWith("/api/v1/gestao/proprietarios")) {
      return res.end(JSON.stringify({ itens: [{ id: 1, nome: "Proprietário fictício", telefone: "1132334455" }], pagina: 0, totalPaginas: 1 }));
    }
    if (req.method === "POST" && ["/api/v1/gestao/imoveis", "/api/v1/gestao/proprietarios"].includes(req.url)) {
      try {
        let body = "";
        for await (const parte of req) body += parte;
        const { cep, telefone } = JSON.parse(body);
        const valido = req.url.endsWith("/imoveis") ? /^[0-9]{8}$/.test(cep) : /^[0-9]{10,11}$/.test(telefone);
        res.statusCode = valido ? 201 : 400;
        return res.end(JSON.stringify(valido ? { id: 2 } : { detail: "Formato enviado à API incorreto." }));
      } catch {
        res.statusCode = 400;
        return res.end("{}");
      }
    }
  }
  res.statusCode = 401; res.end(JSON.stringify({ detail: "Credenciais inválidas ou sessão expirada." }));
}).listen(18089, "127.0.0.1");
