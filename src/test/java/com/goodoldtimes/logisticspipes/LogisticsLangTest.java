package com.goodoldtimes.logisticspipes;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Every text of Logistics Pipes exists in both languages with the planned value. */
class LogisticsLangTest {
	private static final Path LANG = Path.of("src/main/resources/assets/good-old-times/lang");

	/** Key, English, Portuguese. */
	private static final String[][] TABLE = {
		{"block.good-old-times.basic_logistics_pipe", "Basic Logistics Pipe", "Cano Logístico Básico"},
		{"block.good-old-times.request_logistics_pipe", "Request Logistics Pipe", "Cano Logístico de Pedido"},
		{"block.good-old-times.provider_logistics_pipe", "Provider Logistics Pipe", "Cano Logístico Provedor"},
		{"block.good-old-times.crafting_logistics_pipe", "Crafting Logistics Pipe", "Cano Logístico de Fabricação"},
		{"block.good-old-times.satellite_logistics_pipe", "Satellite Logistics Pipe", "Cano Logístico Satélite"},
		{"block.good-old-times.supplier_logistics_pipe", "Supplier Logistics Pipe", "Cano Logístico Fornecedor"},
		{"block.good-old-times.builder_supplier_logistics_pipe", "Builder Supplier Logistics Pipe", "Cano Logístico Fornecedor de Construtor"},
		{"block.good-old-times.liquid_supplier_logistics_pipe", "Liquid Supplier Logistics Pipe", "Cano Logístico Fornecedor de Líquido"},
		{"block.good-old-times.logistics_chassis_mk1", "Logistics Chassis Mk1", "Chassi Logístico Mk1"},
		{"block.good-old-times.logistics_chassis_mk2", "Logistics Chassis Mk2", "Chassi Logístico Mk2"},
		{"block.good-old-times.logistics_chassis_mk3", "Logistics Chassis Mk3", "Chassi Logístico Mk3"},
		{"block.good-old-times.logistics_chassis_mk4", "Logistics Chassis Mk4", "Chassi Logístico Mk4"},
		{"block.good-old-times.logistics_chassis_mk5", "Logistics Chassis Mk5", "Chassi Logístico Mk5"},
		{"item.good-old-times.logistics_network_monitor", "Network Monitor", "Monitor de Rede"},
		{"item.good-old-times.logistics_remote_orderer", "Remote Orderer", "Pedidor Remoto"},
		{"item.good-old-times.logistics_module_blank", "Blank Module", "Módulo em Branco"},
		{"item.good-old-times.logistics_module_item_sink", "Item Sink Module", "Módulo Coletor de Itens"},
		{"item.good-old-times.logistics_module_passive_supplier", "Passive Supplier Module", "Módulo Fornecedor Passivo"},
		{"item.good-old-times.logistics_module_extractor", "Extractor Module", "Módulo Extrator"},
		{"item.good-old-times.logistics_module_polymorphic_item_sink", "Polymorphic Item Sink Module", "Módulo Coletor Polimórfico"},
		{"item.good-old-times.logistics_module_quick_sort", "Quick Sort Module", "Módulo Organizador Rápido"},
		{"item.good-old-times.logistics_module_terminus", "Terminus Module", "Módulo Término"},
		{"item.good-old-times.logistics_module_extractor_mk2", "Extractor Module Mk2", "Módulo Extrator Mk2"},
		{"item.good-old-times.logistics_module_provider", "Provider Module", "Módulo Provedor"},
		{"container.good-old-times.logistics.item_sink.title", "Items wanted here", "Itens aceitos aqui"},
		{"container.good-old-times.logistics.terminus.title", "Items that end here", "Itens que terminam aqui"},
		{"container.good-old-times.logistics.passive_supplier.title", "Items to keep here", "Itens a manter aqui"},
		{"container.good-old-times.logistics.default_route", "Default route:", "Rota padrão:"},
		{"container.good-old-times.logistics.yes", "Yes", "Sim"},
		{"container.good-old-times.logistics.no", "No", "Não"},
		{"container.good-old-times.logistics.provider.title", "Items to provide (empty: all)", "Itens a fornecer (vazio: todos)"},
		{"container.good-old-times.logistics.provider.include", "Include", "Incluir"},
		{"container.good-old-times.logistics.provider.exclude", "Exclude", "Excluir"},
		{"container.good-old-times.logistics.switch", "Switch", "Trocar"},
		{"container.good-old-times.logistics.provider.mode", "Mode: %s", "Modo: %s"},
		{"container.good-old-times.logistics.mode.normal", "Normal", "Normal"},
		{"container.good-old-times.logistics.mode.leave_first", "Leave first stack", "Deixar a primeira pilha"},
		{"container.good-old-times.logistics.mode.leave_last", "Leave last stack", "Deixar a última pilha"},
		{"container.good-old-times.logistics.mode.leave_first_and_last", "Leave first and last stacks", "Deixar a primeira e a última"},
		{"container.good-old-times.logistics.mode.leave_one", "Leave one item per stack", "Deixar um item por pilha"},
		{"container.good-old-times.logistics.supplier.title", "Items to keep stocked", "Itens a manter em estoque"},
		{"container.good-old-times.logistics.liquid_supplier.title", "Liquids to keep stocked", "Líquidos a manter em estoque"},
		{"container.good-old-times.logistics.supplier.partial", "Partial requests: %s", "Pedidos parciais: %s"},
		{"container.good-old-times.logistics.crafting.inputs", "Inputs", "Entradas"},
		{"container.good-old-times.logistics.crafting.output", "Output", "Saída"},
		{"container.good-old-times.logistics.crafting.inventory", "Inventory", "Inventário"},
		{"container.good-old-times.logistics.crafting.satellite", "Satellite: %s", "Satélite: %s"},
		{"container.good-old-times.logistics.crafting.off", "Off", "Desligado"},
		{"container.good-old-times.logistics.crafting.show", "Show", "Mostrar"},
		{"container.good-old-times.logistics.crafting.import", "Import", "Importar"},
		{"container.good-old-times.logistics.satellite.title", "Satellite ID", "Id do satélite"},
		{"container.good-old-times.logistics.extractor.title", "Extract from", "Extrair de"},
		{"container.good-old-times.logistics.extractor.default", "Default", "Padrão"},
		{"container.good-old-times.logistics.extractor.top", "Top", "Cima"},
		{"container.good-old-times.logistics.extractor.side", "Side", "Lado"},
		{"container.good-old-times.logistics.extractor.bottom", "Bottom", "Baixo"},
		{"container.good-old-times.logistics.order.title", "Request items", "Pedir itens"},
		{"container.good-old-times.logistics.order.page", "Page %s / %s", "Página %s / %s"},
		{"container.good-old-times.logistics.order.amount", "Amount", "Quantidade"},
		{"container.good-old-times.logistics.order.request", "Request", "Pedir"},
		{"container.good-old-times.logistics.order.refresh", "Refresh", "Atualizar"},
		{"container.good-old-times.logistics.order.history", "History", "Histórico"},
		{"container.good-old-times.logistics.order.filter.both", "Both", "Ambos"},
		{"container.good-old-times.logistics.order.filter.craft", "Craft", "Fabricar"},
		{"container.good-old-times.logistics.order.filter.supply", "Supply", "Estoque"},
		{"container.good-old-times.logistics.history.title", "%s: history", "%s: histórico"},
		{"container.good-old-times.logistics.history.start", "20 minutes ago", "Há 20 minutos"},
		{"container.good-old-times.logistics.history.now", "Now", "Agora"},
		{"container.good-old-times.logistics.stats.inbound", "Inbound:", "Chegando:"},
		{"container.good-old-times.logistics.stats.outbound", "Outbound:", "Saindo:"},
		{"container.good-old-times.logistics.stats.session", "Session", "Sessão"},
		{"container.good-old-times.logistics.stats.lifetime", "Lifetime", "Total"},
		{"container.good-old-times.logistics.stats.sent", "Sent:", "Enviados:"},
		{"container.good-old-times.logistics.stats.received", "Received:", "Recebidos:"},
		{"container.good-old-times.logistics.stats.relayed", "Relayed:", "Repassados:"},
		{"container.good-old-times.logistics.stats.close", "Esc closes", "Esc fecha"},
		{"message.good-old-times.logistics.request_done", "Request accepted.", "Pedido aceito."},
		{"message.good-old-times.logistics.request_missing", "Missing: %s", "Faltando: %s"},
		{"message.good-old-times.logistics.request_loop", "Request cancelled: the recipes form a loop.", "Pedido cancelado: as receitas formam um ciclo."},
		{"gate.good-old-times.trigger.logistics_supplier_failed", "Supplier request failed", "Pedido do fornecedor falhou"},
		{"gate.good-old-times.action.logistics_disable_pipe", "Disable pipe", "Desativar cano"},
		{"itemGroup.good-old-times.logisticspipes", "Logistics Pipes", "Logistics Pipes"},
	};

	private static Map<String, String> load(String file) throws IOException {
		Map<String, String> all = new LinkedHashMap<>();
		try (Reader reader = Files.newBufferedReader(LANG.resolve(file), StandardCharsets.UTF_8)) {
			JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
			json.entrySet().forEach(e -> {
				if (e.getKey().contains("logistics")) {
					all.put(e.getKey(), e.getValue().getAsString());
				}
			});
		}
		return all;
	}

	@Test
	void everyKeyIsInBothFiles() throws IOException {
		List<String> planned = new ArrayList<>();
		for (String[] row : TABLE) {
			planned.add(row[0]);
		}
		assertEquals(planned, new ArrayList<>(load("en_us.json").keySet()));
		assertEquals(planned, new ArrayList<>(load("pt_br.json").keySet()));
	}

	@Test
	void valuesAreThePlannedOnes() throws IOException {
		Map<String, String> en = load("en_us.json");
		Map<String, String> pt = load("pt_br.json");
		for (String[] row : TABLE) {
			assertEquals(row[1], en.get(row[0]), row[0]);
			assertEquals(row[2], pt.get(row[0]), row[0]);
		}
	}

	@Test
	void placeholdersMatch() throws IOException {
		Map<String, String> en = load("en_us.json");
		Map<String, String> pt = load("pt_br.json");
		for (String key : en.keySet()) {
			assertEquals(count(en.get(key)), count(pt.get(key)), key);
		}
	}

	private static int count(String value) {
		return value.split("%s", -1).length - 1;
	}
}
