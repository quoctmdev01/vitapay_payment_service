package vn.paytech.provider.gateway.entity;

import java.time.LocalDateTime;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.Table;
import javax.persistence.Temporal;
import javax.persistence.TemporalType;

import org.hibernate.validator.constraints.Length;

import com.fasterxml.jackson.annotation.JsonFormat;

import lombok.Getter;
import lombok.Setter;

@Entity
@Table(schema = "user_schema", name = "user")
@Getter
@Setter
public class User {
	@Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String phone;
    private String email;
    private String userName;
    private String fullName;
    private String password;
    private String gender;
    private String address;
    private String district;
    private String deviceId;
    private String city;
    private String country;
    private String postCode;
    private String clientType;
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
    @Temporal(TemporalType.DATE)
    private LocalDateTime birthDate;
    private String identity;
    private Integer version;// will remove deprecate
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "dd-MM-yyyy")
    @Temporal(TemporalType.DATE)
    private LocalDateTime identityDate;

    @Length(max = 1024)
    private String avatar;
    private String verifyCode;
    private String verifyKey;//hash

    private String alertStatus;
    private String alertType;
    private String provider;
    private Long refUserId;
    private String externalId;
    private String level;
    private String type;
    private String status;
    private String emailStatus;
    private String note;
    private LocalDateTime createDate;
    private String channel;
    private LocalDateTime updateDate;
}
