package tekniker.dataspace.connector.data.plane.ws.exception;

import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;

public class ExceptionHandler implements ExceptionMapper<ExceptionEntity> {
    public Response toResponse(ExceptionEntity exception) {
        
    	Response.Status status;
        
    	//String message= "CODE " + exception.message;
        status = Response.Status.OK;
        
        //Response.ok(message);
        
        Response.status(status);
        
        String jsonResponse="{" +
        		" \"error\":{" +
        		" \"code\": "+ exception.getCode() + 
        		", \"message\":" + "\"" +  exception.getMessage() + "\"" 
        		+ ", \"function\":" +  "\"" + exception.getFunction()+ "\"" 
        		+ ", \"params\":" +  "\"" + exception.getParams()+ "\""
        		+ " }"
        		+ " }"; 
        
        return Response.status(status).entity(jsonResponse).build();
        
        //return Response.status(status).header(message,"nacho").build();
    }
    
    
}
