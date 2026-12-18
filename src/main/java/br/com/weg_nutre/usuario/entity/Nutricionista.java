package br.com.weg_nutre.usuario.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "tb_nutricionista", schema = "public")
@PrimaryKeyJoinColumn(name = "id_usuario")
public class Nutricionista extends Usuario {

	@Column(name = "matricula", nullable = false, unique = true, length = 30)
	private String matricula;

	@Column(name = "crn", nullable = false, unique = true, length = 30)
	private String crn;
}
