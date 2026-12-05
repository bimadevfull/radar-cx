package br.com.radarcx.dto;

import br.com.radarcx.entity.Loja;

public record LojaResponse(Long id, String nome, String cidade) {

    public static LojaResponse de(Loja loja) {
        return new LojaResponse(loja.getId(), loja.getNome(), loja.getCidade());
    }
}
