package vn.paytech.payment.service.tokenization;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import vn.paytech.payment.common.JConstants.TokenType;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface TokenFacadeHandler {

	TokenType value();

}
