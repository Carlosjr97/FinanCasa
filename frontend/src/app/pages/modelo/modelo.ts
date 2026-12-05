import { CurrencyPipe, DecimalPipe } from '@angular/common';
import { Component, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { Banco, ExemploPrazo, Regras } from '../../models/simulacao';
import { SimulacaoService } from '../../services/simulacao.service';

const NOME_BANCO: Record<Banco, string> = { CAIXA: 'Caixa', ITAU: 'Itaú' };

// Passo 2: mostra as regras do Minha Casa Minha Vida, com a faixa do cliente em destaque,
// antes de fazer a simulação. As regras vêm do backend, das mesmas constantes usadas no cálculo.
@Component({
  selector: 'app-modelo',
  imports: [RouterLink, CurrencyPipe, DecimalPipe],
  templateUrl: './modelo.html',
  styleUrl: './modelo.scss',
})
export class Modelo {
  private readonly service = inject(SimulacaoService);
  private readonly router = inject(Router);

  protected readonly erro = signal<string | null>(null);
  protected readonly carregando = signal(false);
  protected readonly regras = signal<Regras | null>(null);
  protected readonly erroRegras = signal(false);

  // "1 e 2": as faixas que têm subsídio, para o texto das regras gerais.
  protected readonly faixasComSubsidio = computed(() => {
    const numeros = (this.regras()?.faixas ?? []).filter((f) => f.subsidioMaximo > 0).map((f) => f.numero);
    return numeros.length > 1 ? `${numeros.slice(0, -1).join(', ')} e ${numeros.at(-1)}` : `${numeros[0] ?? ''}`;
  });
  protected readonly subsidioMaximo = computed(() =>
    Math.max(0, ...(this.regras()?.faixas ?? []).map((f) => f.subsidioMaximo)),
  );
  protected readonly prazoMaximo = computed(() =>
    Math.max(0, ...(this.regras()?.prazos ?? []).map((p) => p.prazoMaximoMeses)),
  );
  // Bancos com a mesma regra de prazo aparecem juntos ("Caixa e Itaú"); com regras diferentes, separados.
  protected readonly regrasPrazo = computed(() => {
    const grupos = new Map<string, { nomes: string[]; descricao: string; exemplos: ExemploPrazo[] }>();
    for (const p of this.regras()?.prazos ?? []) {
      const chave = p.descricao + JSON.stringify(p.exemplos);
      const grupo = grupos.get(chave) ?? { nomes: [], descricao: p.descricao, exemplos: p.exemplos };
      grupo.nomes.push(NOME_BANCO[p.banco]);
      grupos.set(chave, grupo);
    }
    return [...grupos.values()].map((g) => ({ ...g, bancos: g.nomes.join(' e ') }));
  });

  constructor() {
    const dados = this.service.dados();
    // Sem dados de identificação (ex.: página recarregada), volta para o formulário.
    if (!dados) {
      this.router.navigate(['/simular']);
      return;
    }
    this.service.regras(dados.renda).subscribe({
      next: (regras) => this.regras.set(regras),
      error: () => this.erroRegras.set(true),
    });
  }

  // ['CAIXA', 'ITAU'] vira "Caixa ou Itaú".
  protected nomesBancos(bancos: Banco[]): string {
    return bancos.map((b) => NOME_BANCO[b]).join(' ou ');
  }

  protected simular(): void {
    const dados = this.service.dados();
    if (!dados) return;
    this.carregando.set(true);
    this.erro.set(null);
    this.service.simular(dados).subscribe({
      // Na faixa 3 o cliente ainda escolhe entre Caixa e Itaú antes de ver o resultado.
      next: (res) => this.router.navigate([res.faixa === 'FAIXA_3' ? '/banco' : '/resultado']),
      error: (e) => {
        this.erro.set(e.error?.mensagem ?? 'Não foi possível simular. Tente de novo.');
        this.carregando.set(false);
      },
    });
  }
}
