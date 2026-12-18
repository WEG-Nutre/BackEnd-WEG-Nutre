package br.com.weg_nutre.usuario.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

@Entity
@Table(name = "tb_ti", schema = "public")
@PrimaryKeyJoinColumn(name = "id_usuario")
public class TI extends Usuario {}
