using System;
using System.Net;
using System.Net.Mail;

namespace WatchStore.Library
{
    public class MailHelper
    {
        public static bool SendMail(string toEmail, string subject, string htmlContent)
        {
            try
            {
                var fromEmail = "tranthimydinh5704@gmail.com"; // Thay bằng email gửi
                var fromPassword = "grdj mjme ymdg grxv"; // Mật khẩu ứng dụng
                var smtpHost = "smtp.gmail.com";
                var smtpPort = 587;

                var client = new SmtpClient(smtpHost, smtpPort)
                {
                    Credentials = new NetworkCredential(fromEmail, fromPassword),
                    EnableSsl = true
                };

                var mailMessage = new MailMessage(fromEmail, toEmail)
                {
                    Subject = subject,
                    Body = htmlContent,
                    IsBodyHtml = true
                };

                client.Send(mailMessage);
                return true;
            }
            catch (Exception ex)
            {
                Console.WriteLine("Lỗi gửi mail: " + ex.Message);
                return false;
            }
        }
    }
}
