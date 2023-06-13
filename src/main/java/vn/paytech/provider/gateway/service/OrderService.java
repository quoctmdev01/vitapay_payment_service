package vn.paytech.provider.gateway.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.extern.slf4j.Slf4j;
import vn.paytech.provider.gateway.common.JCode.OrderCode;
import vn.paytech.provider.gateway.common.JConstants.FormatType;
import vn.paytech.provider.gateway.entity.Order;
import vn.paytech.provider.gateway.exception.RestException;
import vn.paytech.provider.gateway.exception.SaveDataException;
import vn.paytech.provider.gateway.io.vitapay.VO;
import vn.paytech.provider.gateway.repository.OrderRepository;
import vn.paytech.provider.gateway.utils.Utils;

@Service
@Slf4j
public class OrderService {

	@Autowired
	OrderRepository orderRepository;
	
	@Autowired
	ObjectMapper mapper;
	
	public Order findById(String id) {
		Optional<Order> optionalOrder = orderRepository.findById(id);
		return optionalOrder.orElseThrow(() -> new RestException(OrderCode.ORDER_NOT_FOUND.code, "Không tìm thấy đơn hàng"));
	}

	public Order save(Order order) {
		try {
			return orderRepository.save(order);
		} catch (DataAccessException e) {
			log.error("Lỗi khi lưu dữ liệu đơn hàng: " + e.getMessage(), e);
	        throw new SaveDataException("Lỗi cập nhật trạng thái đơn hàng! Vui lòng thử lại!");
		}
	}
	
	public List<Map<String, Object>> getBills(Order order){
		List<Map<String, Object>> lstBills = new ArrayList<Map<String, Object>>();
		if(Utils.isNotEmpty(order.getData())) {
			try {
//				log.debug("order getData: " + mapper.writeValueAsString(order.getData()));
				List<List<Map>> lstObj = mapper.readValue(order.getData(), List.class);
				for(List<Map> objects : lstObj) {
					Map<String, Object> bill = new HashMap<String, Object>();
					int i = 0;
					while(i < objects.size()) {
						String item = mapper.writeValueAsString(objects.get(i));
						VO vo = mapper.readValue(item, VO.class);
						if(vo.getType().equalsIgnoreCase(FormatType.BILLID.name()))
							bill.put(FormatType.BILLID.name(), vo.getValue());
						else if(vo.getType().equalsIgnoreCase(FormatType.CURRENCY.name()))
							bill.put(FormatType.CURRENCY.name(), Long.parseLong(vo.getValue()));
						else if(vo.getType().equalsIgnoreCase(FormatType.FEE.name()))
							bill.put(FormatType.FEE.name(), Long.parseLong(vo.getValue()));
						i++;
					}
					lstBills.add(bill);
				}
			} catch (JsonProcessingException e) {
				e.printStackTrace();
			}
		}else {
			Map<String, Object> bill = new HashMap<String, Object>();
			bill.put(FormatType.BILLID.name(), order.getBillId());
			bill.put(FormatType.CURRENCY.name(), order.getAmount());
			bill.put(FormatType.FEE.name(), order.getFeeFromProvider() != null ? order.getFeeFromProvider() : 0);
			lstBills.add(bill);
		}
		log.debug("list bills: " + lstBills);
		return lstBills;
	}
}
