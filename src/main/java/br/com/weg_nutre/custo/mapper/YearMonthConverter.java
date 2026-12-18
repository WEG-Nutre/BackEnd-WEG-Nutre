package br.com.weg_nutre.custo.mapper;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.time.LocalDate;
import java.time.YearMonth;

@Converter
public class YearMonthConverter implements AttributeConverter<YearMonth, LocalDate> {

	@Override
	public LocalDate convertToDatabaseColumn(YearMonth competencia) {
		return competencia == null ? null : competencia.atDay(1);
	}

	@Override
	public YearMonth convertToEntityAttribute(LocalDate data) {
		return data == null ? null : YearMonth.from(data);
	}
}
