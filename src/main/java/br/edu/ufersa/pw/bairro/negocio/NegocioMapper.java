package br.edu.ufersa.pw.bairro.negocio;

import br.edu.ufersa.pw.bairro.localizacao.dto.EnderecoResolvido;
import br.edu.ufersa.pw.bairro.negocio.dto.NegocioCreate;
import br.edu.ufersa.pw.bairro.negocio.dto.NegocioResponse;
import br.edu.ufersa.pw.bairro.negocio.dto.NegocioUpdate;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface NegocioMapper {

    // O enum de dominio vira o enum do DTO pelo nome. dono nulo (negocio sem dono) gera donoId nulo.
    // distanciaMetros depende da posicao do usuario: quem lista preenche com comDistancia(...).
    @Mapping(source = "dono.id", target = "donoId")
    @Mapping(target = "distanciaMetros", ignore = true)
    @Mapping(target = "seguindo", ignore = true)
    NegocioResponse toResponse(Negocio entity);

    List<NegocioResponse> toResponseList(List<Negocio> entities);

    // Enum do DTO -> enum de dominio, pelo nome.
    CategoriaNegocio toDomain(br.edu.ufersa.pw.bairro.negocio.dto.CategoriaNegocio dto);

    // A entidade nao tem setters: entra pelo construtor validado. O dono nao vem do DTO (o service o define).
    // Rua, bairro, cidade e UF vem do CEP resolvido, nao do cliente.
    default Negocio toEntity(NegocioCreate dto, EnderecoResolvido endereco) {
        return new Negocio(dto.nome(), toDomain(dto.categoria()), endereco.cep(), dto.numero(),
                endereco.logradouro(), endereco.bairro(), endereco.cidade(), endereco.uf(),
                dto.latitude(), dto.longitude(), dto.descricao(), dto.catalogo());
    }

    // Altera pelo metodo de dominio, que valida de novo.
    default void atualizarEntidade(NegocioUpdate dto, EnderecoResolvido endereco, Negocio entity) {
        entity.atualizar(dto.nome(), toDomain(dto.categoria()), endereco.cep(), dto.numero(),
                endereco.logradouro(), endereco.bairro(), endereco.cidade(), endereco.uf(),
                dto.latitude(), dto.longitude(), dto.descricao(), dto.catalogo());
    }
}
