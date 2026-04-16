using System.ComponentModel.DataAnnotations;
using System.ComponentModel.DataAnnotations.Schema;

namespace WatchStore.Models
{
    [Table("OrderDetails")]
    public class MOrderdetail
    {
        [Key]
        public int Id { get; set; }

        [Required]
        public int OrderId { get; set; }

        [Required]
        public int ProductId { get; set; }

        [Required]
        public double Price { get; set; }

        [Required]
        public int Quantity { get; set; }

        [Required]
        public double Amount { get; set; }

        // ✅ Navigation properties
        [ForeignKey("OrderId")]
        public virtual MOrder Order { get; set; }

        [ForeignKey("ProductId")]
        public virtual MProduct Product { get; set; }
    }
}
