package vn.paytech.provider.gateway.io;

import java.util.Date;
import org.springframework.beans.BeanUtils;

import com.fasterxml.jackson.annotation.JsonCreator;

import lombok.Data;
import lombok.Getter;
import lombok.Setter;
import vn.paytech.provider.gateway.entity.Transaction;

@Getter
@Setter
@Data
public class TransactionCreateResponse {
    Transaction data;
}
