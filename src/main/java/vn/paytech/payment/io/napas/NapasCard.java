package vn.paytech.payment.io.napas;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@JsonIgnoreProperties(ignoreUnknown = true)
@Data
@NoArgsConstructor
@AllArgsConstructor
public class NapasCard {

	private String number;
	
	@JsonInclude(Include.NON_NULL)
	private String issueDate;
	
	private String nameOnCard;

	@JsonInclude(Include.NON_NULL)
	private String brand;

	@JsonInclude(Include.NON_NULL)
	private String scheme;

	public NapasCard(String number, String issueDate, String nameOnCard) {
		this.number = number;
		this.issueDate = issueDate;
		this.nameOnCard = nameOnCard;
	}

}
