package tekniker.dataspace.connector.data.plane.ws.exception;

import jakarta.xml.bind.annotation.XmlRootElement;
import jakarta.xml.bind.annotation.XmlType;

@XmlRootElement(name = "KtekExceptionEntity")
@XmlType(
		namespace = "http://eefrmwrk.api.ws",
        propOrder = {"code", "message","function","params"})

public class ExceptionEntity extends Exception{

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;

		
	private int code=0;
	private String message="";
	private String function="";
	private String params="";

	public ExceptionEntity(){}

	public int getCode() {
		return code;
	}

	public void setCode(int code) {
		this.code = code;
	}

	public String getMessage() {
		return message;
	}

	public void setMessage(String message) {
		this.message = message;
	}

	public String getFunction() {
		return function;
	}

	public void setFunction(String function) {
		this.function = function;
	}

	public String getParams() {
		return params;
	}

	public void setParams(String params) {
		this.params = params;
	}
	
	
}
