package tekniker.dataspace.connector.data.plane.server;

import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.crypto.spec.SecretKeySpec;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import dcat.model.DataAddress;
import dcat.model.EndpointProperties;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

import es.tekniker.http.interactions.HttpInteractions;
import es.tekniker.http.model.HttpResponse;

import jakarta.ws.rs.core.MediaType;

public class DataPlaneHttpServer {
	
	private static Logger log = LoggerFactory.getLogger(DataPlaneHttpServer.class);
			
	public DataPlaneHttpServer() {
		
		try{

			log.debug("Initializing 'DataPlaneHttpServer' Implementation'"); 			
			
            log.debug("OK");
            
		}catch (Exception e) {
            log.error("An ERROR occured in 'DataPlaneHttpServer' Implementation': ",e);
        }
		
	}
	
	//Get Data from HttpData Data Source
	public HttpResponse getHttpData(DataAddress origin, String any, Map<String, List<String>> queryParams) throws Exception {
		
		HttpResponse httpresponse = null;
		
		try {

			HttpInteractions httpInteractions = new HttpInteractions(true);

			String path = buildPath(origin, any, queryParams);
       		log.info("Get HttpData from {}", path);
			
			log.debug("Connecting to "+ path +" ...");
			httpInteractions.setConnection(path, "GET");
			log.debug("OK");
			
			log.debug("Getting headers...");
			for(String header : getHttpSupportedHeaders()) {
				String value = getEndpointProperty(origin, header);
				if(value != null) {
					httpInteractions.addHeader(header, value);
				}
			}
            log.debug("OK");
			
			log.debug("Getting authorization...");
			HashMap<String, String> authorization = getAuthorization(origin);	
			if(authorization != null){
				String header = authorization.keySet().iterator().next();
				httpInteractions.addHeader(header, authorization.get(header));
			}				
            log.info("OK");			
			
			log.debug("Getting response...");	             
            httpresponse = httpInteractions.getResponse();
            log.debug("OK");
            
            if(httpInteractions.getCode()!=200)
            	log.error("Unable to receive the data. Code: "+httpInteractions.getCode());
            else 
            	log.debug("OK. Content-Type: "+httpresponse.getHeaders().get("Content-Type"));
                        		
			log.debug("Disconnecting...");		
			httpInteractions.closeConnection();
			log.debug("OK");
			
			return httpresponse;
			
		}catch(Exception e) {
			log.error("Error at getHttpData: "+e.getMessage());
			throw e;
		}
	}

	private String buildPath(DataAddress origin, String any, Map<String, List<String>> queryParams) throws Exception {
		
		// Base URL
		String baseUrl = getEndpointProperty(origin, "https://w3id.org/edc/v0.0.1/ns/baseUrl");

		// Normalizar baseUrl (sin barra final)
		if (baseUrl.endsWith("/")) 
			baseUrl = baseUrl.substring(0, baseUrl.length() - 1);

		// Separar baseUrl y posibles query params
		String[] parts = baseUrl.split("\\?", 2);
		baseUrl = parts[0]; // baseUrl limpio sin query params

		// Mapa final de query params
		Map<String, List<String>> finalParams = new HashMap<>();

		// Parsear query params existentes en la baseUrl
		if (parts.length > 1) {
			String[] params = parts[1].split("&");
			for (String param : params) {
				if (param.isEmpty()) continue;

				String[] kv = param.split("=", 2);
				String key = URLDecoder.decode(kv[0], StandardCharsets.UTF_8);
				if (key.isEmpty()) continue; // ignorar claves vacías
				String value = kv.length > 1 ? URLDecoder.decode(kv[1], StandardCharsets.UTF_8) : "";

				finalParams.computeIfAbsent(key, k -> new ArrayList<>());
				if (!finalParams.get(key).contains(value)) {
					finalParams.get(key).add(value);
				}
			}
		}

		// Añadir query params adicionales
		if (queryParams != null) {
			for (Map.Entry<String, List<String>> entry : queryParams.entrySet()) {
				if (entry.getKey().isEmpty()) continue;

				finalParams.computeIfAbsent(entry.getKey(), k -> new ArrayList<>());
				for (String value : entry.getValue()) {
					if (!finalParams.get(entry.getKey()).contains(value)) {
						finalParams.get(entry.getKey()).add(value);
					}
				}
			}
		}

		StringBuilder pathBuilder = new StringBuilder(baseUrl);

		// Añadir path dinámico
		if (any != null && !any.isEmpty()) {
			pathBuilder.append("/").append(any);
		}

		// Añadir query params finales
		if (!finalParams.isEmpty()) {
			pathBuilder.append("?");
			boolean first = true;
			for (Map.Entry<String, List<String>> entry : finalParams.entrySet()) {
				String encodedKey = URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8).replace("+", "%20");
				for (String value : entry.getValue()) {
					if (!first) pathBuilder.append("&");
					String encodedValue = URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
					pathBuilder.append(encodedKey).append("=").append(encodedValue);
					first = false;
				}
			}
		}
		
		return pathBuilder.toString();
	}
	
	public ArrayList<String> getHttpSupportedHeaders() throws Exception {
		
		ArrayList<String> headers = new ArrayList<String>();
		
		try {
			
			headers.add("link");
		
			return headers;
			
		}catch(Exception e) {
			log.error("error at getHttpSupportedHeaders: "+e.getMessage());
			throw e;
		}
	}
	
	public HashMap<String, String> getAuthorization(DataAddress origin) throws Exception {
		
		HashMap<String, String> authorization = new HashMap<>();
		
		try {
			
			String header = getEndpointProperty(origin, "https://w3id.org/edc/v0.0.1/ns/authType");
			
			if(header != null) {

				String value = null;

				if(header.equalsIgnoreCase("Bearer"))
					value = "Bearer "+getEndpointProperty(origin, "https://w3id.org/edc/v0.0.1/ns/authorization");
				else if(header.equalsIgnoreCase("X-API-KEY"))
					value = getEndpointProperty(origin, "https://w3id.org/edc/v0.0.1/ns/authorization");
				else
					log.error("Authorization Type "+header+" not supported");

				if(value != null)
					authorization.put(header, value);

			}

			return authorization;
			
		}catch(Exception e) {
			log.error("error at getAuthorization: "+e.getMessage());
			throw e;
		}
	}
	
	//Post Data to HttpData Data Sink
	public HttpResponse postHttpData(DataAddress destination, HttpResponse response) throws Exception {
		
		HttpResponse httpresponse = null;
		
		try {
			
			String contentType = response.getHeaders().get("Content-Type");
	        
			if (contentType.contains(MediaType.APPLICATION_JSON) || contentType.contains(MediaType.APPLICATION_XML)  ||
	        		contentType.contains(MediaType.TEXT_PLAIN)) {
				
				httpresponse = postHttpStringData(destination, response);
				
			}else if (contentType.contains("application/pdf") || contentType.contains(MediaType.APPLICATION_OCTET_STREAM)) {
				
				httpresponse = postHttpMultipartFile(destination, response);
	
			}
			
			return httpresponse;
			
		}catch(Exception e) {
			log.error("Error at postHttpData: "+e.getMessage());
			throw e;
		}
	}
	
	public HttpResponse postHttpStringData(DataAddress destination, HttpResponse response) throws Exception {
	       
		HttpResponse httpresponse = null;
		
		try {

			HttpInteractions httpInteractions = new HttpInteractions(true);
			
			String path = getEndpointProperty(destination, "https://w3id.org/edc/v0.0.1/ns/baseUrl");
			log.info("Post HttpData to "+path);
			        				
			log.debug("Connecting to "+ path + "...");
        	httpInteractions.setConnection(path, "POST");
			log.debug("OK");
			
			httpInteractions.addHeader("Content-Type", response.getHeaders().get("Content-Type"));
			
            log.debug("Post Data...");
            httpInteractions.pushRawData(response.getPayload().toString());
            log.debug("OK");
            
        	log.debug("Getting response...");	            
            httpresponse = httpInteractions.getResponse();
            
            if(httpInteractions.getCode()!=200)
            	log.warn("Unable to post data. Code: "+httpInteractions.getCode());
            			
			log.debug("Disconnecting...");		
			httpInteractions.closeConnection();
			log.debug("OK");
			
			return httpresponse;

        } catch (Exception e) {
        	log.error("Error at postHttpStringData: "+e.getMessage());
			throw e;
        } 
    }
	
	public HttpResponse postHttpMultipartFile(DataAddress destination, HttpResponse response) throws Exception {
		
		HttpResponse httpresponse = null;

		
		try {

			HttpInteractions httpInteractions = new HttpInteractions(true);
			
			log.info("Post postHttpMultipartFile");
			String path = getEndpointProperty(destination, "https://w3id.org/edc/v0.0.1/ns/baseUrl");
			log.info("Path: "+path);
						
			log.debug("Connecting to "+ path + "...");
        	httpInteractions.setConnection(path, "POST");
			log.debug("OK");
	        
	        String boundary = UUID.randomUUID().toString();
	        httpInteractions.addHeader("Content-Type", "multipart/form-data; boundary=" + boundary);
	        
            log.info("Post Data...");
	        httpInteractions.pushFilePart("file", response.getHeaders().get("filename"), (byte[])response.getPayload(), boundary);
	        log.debug("OK");
	        
	    	log.debug("Getting response...");	            
            httpresponse = httpInteractions.getResponse();
            
            if(httpInteractions.getCode()!=200)
            	log.warn("Unable to post data. Code: "+httpInteractions.getCode());
            
            log.debug("OK");
	        
	        log.debug("Disconnecting...");        
	        httpInteractions.closeConnection();
	        log.debug("OK");
	        
	        return httpresponse;

	    } catch (Exception e) {
	    	log.error("Error at postHttpMultipartFile: "+e.getMessage());
			throw e;
	    } 
    }
	
	//Get Endpoint Properties
	public String getEndpointProperty(DataAddress dataaddress, String endpointProperty) throws Exception {
		
		try {
			
			for (EndpointProperties ep : dataaddress.getEndpointproperties()) {
				if (ep.getName().equals(endpointProperty)) {
					return ep.getValue();
				}
			}
			
			return null;
			
		}catch(Exception e) {
			log.error("error at getEndpointProperty: "+e.getMessage());
			throw e;
		}
	}
	
	//Get DataAddress from Token
	public Jws<Claims> validateJWT (String token) {
		
		try {
			
			String secret = "asdfSFS34wfsdfsdfSDSD32dfsddDDerQSNCK34SOWEK5354fdgdf4";
			
		    Key hmacKey = new SecretKeySpec(Base64.getDecoder().decode(secret), 
		                                        SignatureAlgorithm.HS256.getJcaName());

		    Jws<Claims> jwt = Jwts.parserBuilder()
		                .setSigningKey(hmacKey)
		                .build()
		                .parseClaimsJws(token);
		    		    
			return jwt;
			
		}catch(Exception e) {
			log.error("Error at validateJWT: "+e.getMessage());
			return null;
		}
		
	}

	
}
