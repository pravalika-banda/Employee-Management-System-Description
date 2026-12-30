package com.EmployeeManagement.Employee.Management.ServiceImpl;

import com.EmployeeManagement.Employee.Management.Entity.Admins;
import com.EmployeeManagement.Employee.Management.Entity.OtpVerification;
import com.EmployeeManagement.Employee.Management.RequestEntity.LoginReq;
import com.EmployeeManagement.Employee.Management.Security.JwtUtil;
import com.EmployeeManagement.Employee.Management.repository.AdminRepository;
import com.EmployeeManagement.Employee.Management.repository.OtpVerificationRepository;
import com.EmployeeManagement.Employee.Management.response.Response;
import com.EmployeeManagement.Employee.Management.util.Status;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import com.EmployeeManagement.Employee.Management.Service.AuthService;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    @Autowired
    AdminRepository adminRepository;

    @Autowired
    OtpVerificationRepository otpVerificationRepository;

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil  jwtUtil;

    final String mailurl = "https://api.resend.com/emails";

    // otp send through email
    public void sendOtpEmail(String toEmail, String otp) {

//        send mail using resend
        String url = "https://api.resend.com/emails";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(System.getenv("RESEND_API_KEY"));
        Map<String, Object> body = new HashMap<>();
        body.put("from", "onboarding@resend.dev");
        body.put("to", new String[]{toEmail});
        body.put("subject", "Your OTP for Email Verification in Employee management");
        body.put("html", "<p>Your OTP for Employee management is: <b>" + otp + "</b>. It expires in 5 minutes.</p>");
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        restTemplate.postForEntity(url, entity, String.class);
    }


    //    sending any mail function (a failed email must not break the request)
    public void sendmail(String toEmail, String subject, String data) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(System.getenv("RESEND_API_KEY"));
            Map<String, Object> body = new HashMap<>();
            body.put("from","onboarding@resend.dev");
            body.put("to",  new String[]{toEmail});
            body.put("subject", subject);
            body.put("html", data);
            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            restTemplate.postForEntity(mailurl, entity, String.class);
        } catch (Exception e) {
            log.warn("Could not send email to {}: {}", toEmail, e.getMessage());
        }
    }


    //    send Login Email (a failed email must not break the login)
    @Async
    public  void  sendLoginEmail(String toEmail, String name) {
        try {
            String url = "https://api.resend.com/emails";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.setBearerAuth(System.getenv("RESEND_API_KEY"));

            Map<String, Object> body = new HashMap<>();
            body.put("from", "onboarding@resend.dev");
            body.put("to", new String[]{toEmail});
            body.put("subject", "Login Alert Employee Management");
            body.put("html", "Hello <b>" + name + "</b>,<br>Your Employee management account has been logged in.<br>If this was not you, contact support.");

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            restTemplate.postForEntity(url, entity, String.class);
        } catch (Exception e) {
            log.warn("Could not send login email to {}: {}", toEmail, e.getMessage());
        }
    }



    //    register the admin
    @Override
    public Response adminRegister(Admins admin) {
        Response response=new Response();
        Admins admins=adminRepository.findAdminsByAdminEmail(admin.getAdminEmail());
        if(admin!=null && admin.getAdminName()!=null && admin.getAdminPassword()!=null &&
                admin.getAdminEmail()!=null && admin.getAdminMobile()!=null ){

            Admins preadmin=adminRepository.findAdminsByAdminEmail(admin.getAdminEmail());

            if(preadmin!=null){
                System.out.println(preadmin.getAdminEmail());
                System.out.println(preadmin);
                response.setData("This email has already been registered");
                response.setStatus(Status.FAIL);
                return  response;
            }

            boolean isEmailVerify=otpVerificationRepository.findTopByIdentifierOrderByIdDesc(admin.getAdminEmail()).isVerified();
            admin.setVerifed(isEmailVerify);
            admin.setAdminPassword(passwordEncoder.encode(admin.getAdminPassword()));
            adminRepository.save(admin);
            response.setData("register success");
            response.setStatus(Status.SUCCESS);

            String toEmail=admin.getAdminEmail();
            String subject="Registration successfully";
            String data="<p>Hello <p>"+admin.getAdminName()+"<p> Your registration are successful, login using your mail and password.</p>";
            sendmail(toEmail,subject,data);

        }else {
            response.setData("register fail");
            response.setStatus(Status.FAIL);
        }
        return  response;
    }


    @Override
    public Response adminLogin(LoginReq loginReq) {
        Admins admins=adminRepository.findAdminsByAdminEmail(loginReq.getEmail());
        Response response =new Response();
        if(admins!=null){

            if(passwordEncoder.matches(loginReq.getPassword(),admins.getAdminPassword())){
                String token=jwtUtil.generateToken(admins.getAdminEmail());
                Map<String, Object> resData = new HashMap<>();
                resData.put("token", token);
                resData.put("adminId", admins.getAdminId());
                resData.put("adminName", admins.getAdminName());
                resData.put("adminEmail", admins.getAdminEmail());
                resData.put("adminMobile", admins.getAdminMobile());
                resData.put("isLogin", admins.isVerifed());
                resData.put("companyName", admins.getCompanyName());

                response.setData(resData);
                response.setStatus(Status.SUCCESS);
                sendLoginEmail(admins.getAdminEmail(), admins.getAdminName());
            }else{
                response.setData("Inncorrect password");
                response.setStatus(Status.FAIL);
            }
        }else {
            response.setData("Username or Email is incorrect");
            response.setStatus(Status.FAIL);
        }
        return response;
    }

    //    verify the otp through email and mobile
    @Override
    public String verifyOtp(String idf, String otp) {
        if(otp==null && idf==null){
            return "do not empty";
        }
        OtpVerification otpVerification = otpVerificationRepository.findTopByIdentifierOrderByIdDesc(idf);
        if(otpVerification==null){
            return "not found try  again!";
        }
        if(otpVerification.getOtpCode().equals(otp) && otpVerification.getIdentifier().equals(idf)){
            if (otpVerification.getExpiresAt().isBefore(LocalDateTime.now())) {
                return "OTP expired!";
            }
            otpVerification.setVerified(true);
            otpVerificationRepository.save(otpVerification);
            return "verified successfully!";
        }else{
            return "Invalid OTP!";
        }
    }


    //    genrate and send otp on email
    @Override
    public String sendEmailOtp(String email) {
        OtpVerification otpVerification=new OtpVerification();
        if(email!=null){

            String otp = String.valueOf(100000 + new Random().nextInt(900000));
            otpVerification.setIdentifier(email);
            otpVerification.setOtpCode(otp);
            otpVerification.setExpiresAt(LocalDateTime.now().plusMinutes(5));
            otpVerificationRepository.save(otpVerification);
            sendOtpEmail(email, otp);
            return "Your otp sent successfully on "+otpVerification.getIdentifier()+" that expires in 5 minutes";

        }
        return "something went wrong try again";
    }
}