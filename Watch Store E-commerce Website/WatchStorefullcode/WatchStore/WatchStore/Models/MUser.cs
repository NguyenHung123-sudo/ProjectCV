using System;
using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace WatchStore.Models
{
    [Table("Users")]
    public class MUser
    {
        [Key]
        [Required]
        public int ID { get; set; }

        [Required(ErrorMessage = "Họ tên không được để trống")]
        [StringLength(100)]
        public string FullName { get; set; }

        [Required(ErrorMessage = "Tên đăng nhập không được để trống")]
        [StringLength(50)]
        public string Name { get; set; }

        [Required(ErrorMessage = "Mật khẩu không được để trống")]
        [StringLength(255)]
        public string Password { get; set; }

        [Required(ErrorMessage = "Email không được để trống")]
        [EmailAddress(ErrorMessage = "Email không hợp lệ")]
        [StringLength(100)]
        public string Email { get; set; }

        [Required(ErrorMessage = "Số điện thoại không được để trống")]
        [StringLength(20)]
        public string Phone { get; set; }

        [StringLength(255)]
        public string Address { get; set; }

        [StringLength(255)]
        public string Image { get; set; }

        public int Gender { get; set; } = 1; // 1 = Nam, 0 = Nữ (nếu có dùng)

        public int Status { get; set; } = 1; // 1 = hoạt động, 0 = khoá

        public int Access { get; set; } = 1;
        // ✅ 1 = User, 0 = Admin

        public DateTime Created_at { get; set; } = DateTime.Now;
        public int Created_by { get; set; } = 1;

        public DateTime Updated_at { get; set; } = DateTime.Now;
        public int Updated_by { get; set; } = 1;
        public string ResetPasswordToken { get; set; }
        public DateTime? ResetPasswordExpiry { get; set; }

    }
}
