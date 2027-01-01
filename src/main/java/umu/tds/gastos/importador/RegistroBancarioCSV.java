package umu.tds.gastos.importador;

import java.util.Objects;

public class RegistroBancarioCSV {

	private final int numeroLinea;
	private final String date;
	private final String account;
	private final String category;
	private final String subcategory;
	private final String note;
	private final String payer;
	private final String amount;
	private final String currency;

	public RegistroBancarioCSV(int numeroLinea, String date, String account, String category,
			String subcategory, String note, String payer, String amount, String currency) {
		if (numeroLinea <= 0) {
			throw new IllegalArgumentException("El número de línea debe ser positivo.");
		}
		this.numeroLinea = numeroLinea;
		this.date = Objects.requireNonNull(date, "El campo date no puede ser nulo.");
		this.account = Objects.requireNonNull(account, "El campo account no puede ser nulo.");
		this.category = Objects.requireNonNull(category, "El campo category no puede ser nulo.");
		this.subcategory = Objects.requireNonNull(subcategory, "El campo subcategory no puede ser nulo.");
		this.note = Objects.requireNonNull(note, "El campo note no puede ser nulo.");
		this.payer = Objects.requireNonNull(payer, "El campo payer no puede ser nulo.");
		this.amount = Objects.requireNonNull(amount, "El campo amount no puede ser nulo.");
		this.currency = Objects.requireNonNull(currency, "El campo currency no puede ser nulo.");
	}

	public int getNumeroLinea() {
		return numeroLinea;
	}

	public String getDate() {
		return date;
	}

	public String getAccount() {
		return account;
	}

	public String getCategory() {
		return category;
	}

	public String getSubcategory() {
		return subcategory;
	}

	public String getNote() {
		return note;
	}

	public String getPayer() {
		return payer;
	}

	public String getAmount() {
		return amount;
	}

	public String getCurrency() {
		return currency;
	}

}