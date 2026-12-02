import { expect, test, type Page } from "@playwright/test";

test.skip(Boolean(process.env.API_URL || process.env.E2E_BASE_URL), "Usa somente contas fictícias da fixture.");

async function entrar(page: Page, perfil: "cliente" | "corretor", retorno = "/conta") {
  await page.goto(`/entrar?retorno=${encodeURIComponent(retorno)}`);
  await page.getByRole("textbox", { name: "E-mail", exact: true }).fill(`${perfil}@fixture.test`);
  await page.getByLabel("Senha", { exact: true }).fill("AcessoTeste123");
  await page.getByRole("button", { name: "Entrar", exact: true }).click();
}

test("logout remove a sessão local mesmo quando o refresh já foi recusado", async ({ page, context, baseURL }) => {
  await entrar(page, "cliente");
  await expect(page.getByRole("heading", { name: "Olá, Cliente fictício", exact: true })).toBeVisible();
  await context.addCookies([{ name: "talisma_renovacao", value: "refresh-expirado", url: baseURL! }]);
  await page.getByRole("button", { name: "Sair da conta" }).click();
  await expect(page).toHaveURL(baseURL! + "/");
  const cookies = await context.cookies();
  expect(cookies.some(cookie => ["talisma_acesso", "talisma_renovacao"].includes(cookie.name))).toBe(false);
  await entrar(page, "corretor");
  await expect(page.getByRole("heading", { name: "Painel do corretor", exact: true })).toBeVisible();
});

for (const width of [390, 1280]) {
  test(`troca cliente por corretor e volta a cliente na mesma sessão de navegador (${width}px)`, async ({ page, context }) => {
    await page.setViewportSize({ width, height: 900 });
    await entrar(page, "cliente");
    await expect(page.getByRole("heading", { name: "Olá, Cliente fictício", exact: true })).toBeVisible();
    await page.goto("/imoveis/1");
    const interesse = page.locator("#conteudo details").filter({ has: page.getByText("Falar com o corretor", { exact: true }) });
    await interesse.locator("summary").click();
    await interesse.getByLabel("Telefone", { exact: true }).fill("11900000000");
    await interesse.getByLabel("Mensagem", { exact: true }).fill(`Interesse fictício ${width}`);
    await interesse.getByRole("button", { name: "Enviar interesse", exact: true }).click();
    await expect(interesse.getByText("Alteração salva.")).toBeVisible();
    await page.goto("/conta");
    await page.getByRole("button", { name: "Sair da conta" }).click();
    await expect.poll(async () => (await context.cookies()).some(cookie => cookie.name === "talisma_acesso")).toBe(false);

    // O retorno de um anúncio da navegação anterior não deve levar o corretor à área do cliente.
    await entrar(page, "corretor", "/imoveis/1");
    await expect(page).toHaveURL(/\/painel$/);
    await expect(page.getByRole("heading", { name: "Painel do corretor", exact: true })).toBeVisible();
    if (width < 768) await page.getByText("Menu da área interna", { exact: true }).click();
    await page.getByRole("navigation", { name: "Menu da conta" }).filter({ visible: true })
      .getByRole("link", { name: "Contatos", exact: true }).click();
    await expect(page.getByRole("heading", { name: "Contatos", exact: true })).toBeVisible();
    await expect(page.getByText(`Interesse fictício ${width}`, { exact: true })).toBeVisible();
    await page.reload();
    await expect(page.getByRole("heading", { name: "Painel do corretor", exact: true })).toBeVisible();
    await context.clearCookies({ name: "talisma_acesso" });
    await page.goto("/sessao?retorno=%2Fimoveis%2F1");
    await page.getByRole("button", { name: "Continuar", exact: true }).click();
    await expect(page).toHaveURL(/\/painel$/);
    await expect(page.getByRole("heading", { name: "Painel do corretor", exact: true })).toBeVisible();

    await page.getByRole("button", { name: "Sair da conta" }).click();
    await entrar(page, "cliente", "/painel");
    await expect(page).toHaveURL(/\/conta$/);
    await expect(page.getByRole("heading", { name: "Olá, Cliente fictício", exact: true })).toBeVisible();
    await expect(page.getByRole("heading", { name: "Painel do corretor", exact: true })).toHaveCount(0);
  });
}
