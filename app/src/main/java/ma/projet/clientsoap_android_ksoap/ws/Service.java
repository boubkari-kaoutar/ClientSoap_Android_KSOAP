package ma.projet.clientsoap_android_ksoap.ws;

import org.ksoap2.SoapEnvelope;
import org.ksoap2.serialization.SoapObject;
import org.ksoap2.serialization.SoapSerializationEnvelope;
import org.ksoap2.transport.HttpTransportSE;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import ma.projet.clientsoap_android_ksoap.beans.Compte;
import ma.projet.clientsoap_android_ksoap.beans.TypeCompte;

public class Service {
    // Corrigé : NAMESPACE doit correspondre au package du service Spring Boot
    private static final String NAMESPACE = "http://ws.soap_jaxws_spring.tp.com/";
    private static final String URL = "http://10.0.2.2:8082/services/ws";
    private static final String METHOD_GET_COMPTES = "getComptes";
    private static final String METHOD_CREATE_COMPTE = "createCompte";
    private static final String METHOD_DELETE_COMPTE = "deleteCompte";

    public List<Compte> getComptes() {
        SoapObject request = new SoapObject(NAMESPACE, METHOD_GET_COMPTES);

        SoapSerializationEnvelope envelope = new SoapSerializationEnvelope(SoapEnvelope.VER11);
        envelope.dotNet = false;
        envelope.setOutputSoapObject(request);

        HttpTransportSE transport = new HttpTransportSE(URL);
        List<Compte> comptes = new ArrayList<>();

        try {
            transport.call("", envelope);
            SoapObject response = (SoapObject) envelope.bodyIn;
            SoapObject resultList = (SoapObject) response.getProperty("return");

            if (resultList == null) {
                return Collections.emptyList();
            }

            for (int i = 0; i < resultList.getPropertyCount(); i++) {
                SoapObject soapCompte = (SoapObject) resultList.getProperty(i);

                Long id = getPropertySafelyAsLong(soapCompte, "id");
                double solde = getPropertySafelyAsDouble(soapCompte, "solde");
                Date dateCreation = parseDate(getPropertySafelyAsString(soapCompte, "dateCreation"));
                TypeCompte type = TypeCompte.valueOf(getPropertySafelyAsString(soapCompte, "type"));

                Compte compte = new Compte(id, solde, dateCreation, type);
                comptes.add(compte);
            }
        } catch (Exception e) {
            e.printStackTrace();
            return Collections.emptyList();
        }

        return comptes;
    }

    public boolean createCompte(double solde, TypeCompte type) {
        SoapObject request = new SoapObject(NAMESPACE, METHOD_CREATE_COMPTE);
        request.addProperty("solde", solde);
        request.addProperty("type", type.name());

        SoapSerializationEnvelope envelope = new SoapSerializationEnvelope(SoapEnvelope.VER11);
        envelope.dotNet = false;
        envelope.setOutputSoapObject(request);

        HttpTransportSE transport = new HttpTransportSE(URL);

        try {
            transport.call("", envelope);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteCompte(Long id) {
        SoapObject request = new SoapObject(NAMESPACE, METHOD_DELETE_COMPTE);
        request.addProperty("id", id);

        SoapSerializationEnvelope envelope = new SoapSerializationEnvelope(SoapEnvelope.VER11);
        envelope.dotNet = false;
        envelope.setOutputSoapObject(request);

        HttpTransportSE transport = new HttpTransportSE(URL);

        try {
            transport.call("", envelope);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private String getPropertySafelyAsString(SoapObject soapObject, String propertyName) {
        try {
            Object property = soapObject.getProperty(propertyName);
            return property != null ? property.toString() : "";
        } catch (Exception e) {
            return "";
        }
    }

    private Long getPropertySafelyAsLong(SoapObject soapObject, String propertyName) {
        try {
            String value = getPropertySafelyAsString(soapObject, propertyName);
            return value.isEmpty() ? null : Long.parseLong(value);
        } catch (Exception e) {
            return null;
        }
    }

    private double getPropertySafelyAsDouble(SoapObject soapObject, String propertyName) {
        try {
            String value = getPropertySafelyAsString(soapObject, propertyName);
            return value.isEmpty() ? 0.0 : Double.parseDouble(value);
        } catch (Exception e) {
            return 0.0;
        }
    }

    private Date parseDate(String dateString) {
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            return sdf.parse(dateString);
        } catch (Exception e) {
            return new Date();
        }
    }
}