using System.Security.Cryptography;
using System.Text;

namespace WatchStore.Library // 👈 hoặc WatchStore.Models nếu bạn muốn
{
    public class MyString
    {
        public static string ToSHA256(string value)
        {
            using (SHA256 sha = SHA256.Create())
            {
                byte[] hash = sha.ComputeHash(Encoding.UTF8.GetBytes(value));
                StringBuilder sb = new StringBuilder();
                foreach (byte b in hash)
                {
                    sb.Append(b.ToString("x2"));
                }
                return sb.ToString();
            }
        }
    }
}
