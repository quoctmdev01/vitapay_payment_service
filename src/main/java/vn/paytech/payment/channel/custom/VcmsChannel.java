/**
 * 
 */
package vn.paytech.payment.channel.custom;

import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;

import vn.paytech.payment.channel.DefaultCoreChannel;

/**
 * @author paytechdev
 *
 */
@Component
@Scope("prototype")
public class VcmsChannel extends DefaultCoreChannel {

	@Override
	public boolean isAdmin() {
		return true;
	}
	
}
