import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { Banco as TipoBanco } from '../../models/simulacao';
import { SimulacaoService } from '../../services/simulacao.service';

// Tela extra da faixa 3: o cliente escolhe entre Caixa e Itaú, que seguem as mesmas regras.
@Component({
  selector: 'app-banco',
  imports: [RouterLink],
  templateUrl: './banco.html',
  styleUrl: './banco.scss',
})
export class Banco {
  private readonly service = inject(SimulacaoService);
  private readonly router = inject(Router);

  protected readonly erro = signal<string | null>(null);
  protected readonly carregando = signal<TipoBanco | null>(null);

  constructor() {
    // Só faz sentido para quem já simulou e caiu na faixa 3 (ex.: página recarregada volta ao formulário).
    if (this.service.resultado()?.faixa !== 'FAIXA_3') {
      this.router.navigate(['/simular']);
    }
  }

  protected escolher(banco: TipoBanco): void {
    const dados = this.service.dados();
    if (!dados) return;
    // A simulação feita na tela anterior já é pela Caixa: não precisa chamar a API de novo.
    if (banco === 'CAIXA' && this.service.resultado()?.banco === 'CAIXA') {
      this.router.navigate(['/resultado']);
      return;
    }
    this.carregando.set(banco);
    this.erro.set(null);
    this.service.simular({ ...dados, banco }).subscribe({
      next: () => this.router.navigate(['/resultado']),
      error: (e) => {
        this.erro.set(e.error?.mensagem ?? 'Não foi possível simular. Tente de novo.');
        this.carregando.set(null);
      },
    });
  }
}
